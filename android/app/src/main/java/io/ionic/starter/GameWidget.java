package io.ionic.starter;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

/**
 * GameWidget.java
 *
 * Controlador principal del widget. Extiende AppWidgetProvider.
 * Su única responsabilidad es lanzar WidgetUpdateService cuando
 * Android solicita una actualización del widget (al agregarlo,
 * al reiniciar el dispositivo, etc.).
 *
 * Toda la lógica (API, preferencias, rotación) está en WidgetUpdateService.
 */
public class GameWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager appWidgetManager,
                         int[] appWidgetIds) {

        // Por cada instancia del widget en el launcher...
        for (int widgetId : appWidgetIds) {
            // Lanzar el servicio pasándole el ID del widget a actualizar
            Intent serviceIntent = new Intent(context, WidgetUpdateService.class);
            serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
            context.startService(serviceIntent);
        }
    }

    @Override
    public void onEnabled(Context context) {
        // Se llama la primera vez que se agrega el widget al launcher
        super.onEnabled(context);
    }

    @Override
    public void onDisabled(Context context) {
        // Se llama cuando se elimina la última instancia del widget
        // El servicio se detiene solo cuando ya no hay widget activo
        super.onDisabled(context);
    }
}
