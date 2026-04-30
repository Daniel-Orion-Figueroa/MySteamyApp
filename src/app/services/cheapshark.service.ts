import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

const API_BASE_URL = 'https://www.cheapshark.com/api/1.0';

@Injectable({
  providedIn: 'root'
})
export class CheapSharkService {
  constructor(private http: HttpClient) {}

  async getStores(): Promise<any[]> {
    try {
      const stores: any = await firstValueFrom(this.http.get(`${API_BASE_URL}/stores`));
      return Array.isArray(stores)
        ? stores.map((store: any) => ({
            storeID: store.storeID,
            storeName: store.storeName,
            logo: store.images?.logo
          }))
        : [];
    } catch (error) {
      this.logError(error);
      throw new Error('Error al obtener tiendas de CheapShark');
    }
  }

  async getDealsByTitle(title: string): Promise<any[]> {
    try {
      const params = new HttpParams().set('title', title);
      const deals: any = await firstValueFrom(this.http.get(`${API_BASE_URL}/deals`, { params }));
      return Array.isArray(deals) ? deals : [];
    } catch (error) {
      this.logError(error);
      throw new Error('Error al buscar ofertas por título');
    }
  }

  async getTopDeals(): Promise<any[]> {
    try {
      const params = new HttpParams().set('pageSize', '5');
      const deals: any = await firstValueFrom(this.http.get(`${API_BASE_URL}/deals`, { params }));
      return Array.isArray(deals) ? deals : [];
    } catch (error) {
      this.logError(error);
      throw new Error('Error al obtener top deals de CheapShark');
    }
  }

  private logError(error: unknown) {
    if (error instanceof HttpErrorResponse) {
      console.error('CheapSharkService HTTP error', error.status, error.message, error.error);
    } else {
      console.error('CheapSharkService error', error);
    }
  }
}
