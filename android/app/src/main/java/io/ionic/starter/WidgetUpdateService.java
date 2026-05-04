package io.ionic.starter;

import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * WidgetUpdateService — FASE 3 + 4: API + Descarga de Imágenes
 *
 * Flujo completo:
 *  1. Lee favoriteGame desde CapacitorStorage (SharedPreferences)
 *  2. Si no existe → empty state
 *  3. Si existe → lanza FetchAllDealsTask (AsyncTask):
 *       a) GET /games?id={gameID}  → info + deals[]
 *       b) GET /stores             → mapa storeID → {name, logoPath}
 *       c) Construye List<DealItem>
 *       d) Descarga Bitmap del thumbnail del juego
 *       e) Descarga Bitmap del logo de la primera tienda
 *  4. onPostExecute → aplica primer deal a RemoteViews
 */
public class WidgetUpdateService extends Service {

    // ── Constantes ────────────────────────────────────────────────────────────
    private static final String PREFS_NAME   = "CapacitorStorage";
    private static final String KEY_FAVORITE = "favoriteGame";
    private static final String API_BASE     = "https://www.cheapshark.com/api/1.0";
    private static final String STORES_BASE  = "https://www.cheapshark.com";

    // ── Modelo interno ────────────────────────────────────────────────────────
    static class DealItem {
        String storeID;
        String storeName;
        String storeLogo; // URL relativa del logo (ej: /img/logos/steam.png)
        String price;
        String retailPrice;
        String savings;
    }

    // ── Resultado del AsyncTask ───────────────────────────────────────────────
    static class FetchResult {
        String         gameTitle;
        Bitmap         gameBitmap;
        Map<String, Bitmap> storeLogos = new HashMap<>(); // storeID -> logo Bitmap
        List<DealItem> deals = new ArrayList<>();
    }

    // ── Estado de Rotación ───────────────────────────────────────────────────
    private static Handler rotationHandler;
    private static Runnable rotationRunnable;

    // ─────────────────────────────────────────────────────────────────────────
    int targetWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent != null && intent.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
            targetWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            );
        }

        if (targetWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // ── Paso 1: Leer favorito ─────────────────────────────────────────────
        String favoriteJson = readFavoriteGame(this);

        if (favoriteJson == null) {
            applyEmptyState();
            stopSelf();
            return START_NOT_STICKY;
        }

        // ── Paso 2: Parsear JSON ──────────────────────────────────────────────
        try {
            JSONObject obj    = new JSONObject(favoriteJson);
            String     gameID = obj.optString("gameID", null);
            String     title  = obj.optString("title",  "Juego favorito");
            String     thumb  = obj.optString("thumb",  "");

            if (gameID == null || gameID.isEmpty()) {
                applyEmptyState();
                stopSelf();
                return START_NOT_STICKY;
            }

            // Render placeholder inmediato mientras carga la API
            applyPlaceholder(title);

            // Lanzar AsyncTask
            new FetchAllDealsTask(this, targetWidgetId, title, thumb).execute(gameID);

        } catch (Exception e) {
            e.printStackTrace();
            applyEmptyState();
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    // ── AsyncTask: API + Imágenes ─────────────────────────────────────────────

    @SuppressWarnings("deprecation")
    private static class FetchAllDealsTask extends AsyncTask<String, Void, FetchResult> {

        private final Context ctx;
        private final int     widgetId;
        private final String  fallbackTitle;
        private final String  thumbUrl;

        FetchAllDealsTask(Context ctx, int widgetId, String fallbackTitle, String thumbUrl) {
            this.ctx           = ctx.getApplicationContext();
            this.widgetId      = widgetId;
            this.fallbackTitle = fallbackTitle;
            this.thumbUrl      = thumbUrl;
        }

        @Override
        protected FetchResult doInBackground(String... params) {
            FetchResult result  = new FetchResult();
            result.gameTitle    = fallbackTitle;
            String gameID       = params[0];

            try {
                // ── A. GET /games?id={gameID} ─────────────────────────────────
                String     gamesJson = fetchUrl(API_BASE + "/games?id=" + gameID);
                if (gamesJson == null) return result;

                JSONObject gamesObj  = new JSONObject(gamesJson);
                JSONObject info      = gamesObj.optJSONObject("info");
                JSONArray  dealsArr  = gamesObj.optJSONArray("deals");

                if (info != null) {
                    result.gameTitle = info.optString("title", fallbackTitle);
                }

                // ── B. GET /stores ────────────────────────────────────────────
                // storeID → [ storeName, logoPath ]
                Map<String, String[]> storeMap = new HashMap<>();
                String storesJson = fetchUrl(API_BASE + "/stores");
                if (storesJson != null) {
                    JSONArray storesArr = new JSONArray(storesJson);
                    for (int i = 0; i < storesArr.length(); i++) {
                        JSONObject store     = storesArr.getJSONObject(i);
                        String     storeID   = store.optString("storeID", "");
                        String     storeName = store.optString("storeName", "Tienda");
                        JSONObject images    = store.optJSONObject("images");
                        String     logoPath  = (images != null)
                            ? images.optString("logo", "")
                            : "";
                        storeMap.put(storeID, new String[]{ storeName, logoPath });
                    }
                }

                // ── C. Construir List<DealItem> ───────────────────────────────
                if (dealsArr != null) {
                    for (int i = 0; i < dealsArr.length(); i++) {
                        JSONObject dealJson = dealsArr.getJSONObject(i);
                        DealItem   item     = new DealItem();

                        item.storeID     = dealJson.optString("storeID", "0");
                        item.price       = dealJson.optString("price", "0.00");
                        item.retailPrice = dealJson.optString("retailPrice", "0.00");
                        item.savings     = formatSavings(dealJson.optString("savings", "0"));

                        String[] storeInfo = storeMap.get(item.storeID);
                        if (storeInfo != null) {
                            item.storeName = storeInfo[0];
                            item.storeLogo = storeInfo[1];
                        } else {
                            item.storeName = "Tienda";
                            item.storeLogo = "";
                        }
                        result.deals.add(item);
                    }
                }

                // ── D. Descargar Bitmap del juego ─────────────────────────────
                String imgUrl = (thumbUrl != null && !thumbUrl.isEmpty())
                    ? thumbUrl
                    : (info != null ? info.optString("thumb", "") : "");

                if (!imgUrl.isEmpty()) {
                    result.gameBitmap = downloadBitmap(imgUrl);
                }

                // ── E. Descargar logos de tiendas utilizadas ────────────────────
                for (DealItem deal : result.deals) {
                    if (!result.storeLogos.containsKey(deal.storeID) && deal.storeLogo != null && !deal.storeLogo.isEmpty()) {
                        Bitmap logo = downloadBitmap(STORES_BASE + deal.storeLogo);
                        if (logo != null) {
                            result.storeLogos.put(deal.storeID, logo);
                        }
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }

            return result;
        }

        @Override
        protected void onPostExecute(FetchResult result) {
            AppWidgetManager manager = AppWidgetManager.getInstance(ctx);

            // Detener cualquier rotación previa
            if (rotationHandler != null && rotationRunnable != null) {
                rotationHandler.removeCallbacks(rotationRunnable);
            }

            if (result == null || result.deals.isEmpty()) {
                RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.game_widget);
                // Sin ofertas → empty state con el título disponible
                views.setViewVisibility(R.id.widget_empty_state, View.VISIBLE);
                views.setViewVisibility(R.id.widget_main_content, View.GONE);
                views.setTextViewText(R.id.widget_title, result != null ? result.gameTitle : "");
                views.setTextViewText(R.id.widget_store_name, "Sin ofertas");
                views.setTextViewText(R.id.widget_price, "");
                views.setTextViewText(R.id.widget_retail_price, "");
                views.setTextViewText(R.id.widget_savings, "");
                manager.updateAppWidget(new android.content.ComponentName(ctx, GameWidget.class), views);
            } else {
                rotationHandler = new Handler(Looper.getMainLooper());
                int[] index = {0};

                rotationRunnable = new Runnable() {
                    @Override
                    public void run() {
                        if (result.deals.isEmpty()) return;

                        // IMPORTANTE: Crear un nuevo RemoteViews en cada iteración
                        RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.game_widget);
                        views.setViewVisibility(R.id.widget_empty_state, View.GONE);
                        views.setViewVisibility(R.id.widget_main_content, View.VISIBLE);

                        // Imagen del juego y título fijo
                        if (result.gameBitmap != null) {
                            views.setImageViewBitmap(R.id.widget_game_image, result.gameBitmap);
                        }
                        views.setTextViewText(R.id.widget_title, result.gameTitle);

                        // Datos de la oferta actual
                        DealItem deal = result.deals.get(index[0]);
                        views.setTextViewText(R.id.widget_store_name,   deal.storeName);
                        views.setTextViewText(R.id.widget_price,        "$" + deal.price);
                        views.setTextViewText(R.id.widget_retail_price, "$" + deal.retailPrice);
                        views.setTextViewText(R.id.widget_savings,      "-" + deal.savings + "%");

                        // Logo de la tienda
                        Bitmap storeLogo = result.storeLogos.get(deal.storeID);
                        if (storeLogo != null) {
                            views.setImageViewBitmap(R.id.widget_store_logo, storeLogo);
                        } else {
                            views.setImageViewResource(R.id.widget_store_logo, android.R.color.transparent);
                        }

                        // Actualizar widget usando ComponentName
                        manager.updateAppWidget(new android.content.ComponentName(ctx, GameWidget.class), views);

                        // Siguiente oferta en 5 segundos
                        index[0] = (index[0] + 1) % result.deals.size();
                        rotationHandler.postDelayed(this, 5000);
                    }
                };

                // Iniciar rotación inmediatamente
                rotationHandler.post(rotationRunnable);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String readFavoriteGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_FAVORITE, null);
    }

    private void applyEmptyState() {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        RemoteViews views = new RemoteViews(getPackageName(), R.layout.game_widget);
        views.setViewVisibility(R.id.widget_empty_state, View.VISIBLE);
        views.setViewVisibility(R.id.widget_main_content, View.GONE);
        views.setTextViewText(R.id.widget_title,        "");
        views.setTextViewText(R.id.widget_store_name,   "");
        views.setTextViewText(R.id.widget_price,        "");
        views.setTextViewText(R.id.widget_retail_price, "");
        views.setTextViewText(R.id.widget_savings,      "");
        manager.updateAppWidget(new android.content.ComponentName(this, GameWidget.class), views);
    }

    private void applyPlaceholder(String title) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        RemoteViews views = new RemoteViews(getPackageName(), R.layout.game_widget);
        views.setViewVisibility(R.id.widget_empty_state, View.GONE);
        views.setViewVisibility(R.id.widget_main_content, View.VISIBLE);
        views.setTextViewText(R.id.widget_title,        title);
        views.setTextViewText(R.id.widget_store_name,   "Cargando…");
        views.setTextViewText(R.id.widget_price,        "$—");
        views.setTextViewText(R.id.widget_retail_price, "$—");
        views.setTextViewText(R.id.widget_savings,      "—%");
        manager.updateAppWidget(new android.content.ComponentName(this, GameWidget.class), views);
    }

    /** Descarga el contenido de una URL como String. Solo en hilo de fondo. */
    private static String fetchUrl(String urlString) {
        try {
            URL               url  = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.connect();

            InputStream is     = conn.getInputStream();
            byte[]      buffer = new byte[is.available()];
            is.read(buffer);
            is.close();
            conn.disconnect();
            return new String(buffer);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Descarga una imagen y la devuelve como Bitmap. Solo en hilo de fondo. */
    private static Bitmap downloadBitmap(String urlString) {
        try {
            InputStream stream = new URL(urlString).openStream();
            Bitmap      bitmap = BitmapFactory.decodeStream(stream);
            stream.close();
            return bitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Convierte "74.9226" → "74" */
    private static String formatSavings(String raw) {
        try {
            return String.valueOf((int) Math.round(Double.parseDouble(raw)));
        } catch (Exception e) {
            return "0";
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
