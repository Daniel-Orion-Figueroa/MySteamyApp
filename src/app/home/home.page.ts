import { Component, OnInit } from '@angular/core';
import { CheapSharkService } from '../services/cheapshark.service';

@Component({
  selector: 'app-home',
  templateUrl: 'home.page.html',
  styleUrls: ['home.page.scss'],
  standalone: false,
})
export class HomePage implements OnInit {
  topDeals: any[] = [];
  searchResults: any[] = [];
  searchQuery: string = '';
  isLoading = false;

  constructor(private cheapSharkService: CheapSharkService) {}

  ngOnInit() {
    this.loadTopDeals();
  }

  async loadTopDeals() {
    this.isLoading = true;

    try {
      const res = await this.cheapSharkService.getTopDeals();
      this.topDeals = res;
      console.log('Top deals', res);
    } catch (err) {
      console.error('Error cargando top deals', err);
    } finally {
      this.isLoading = false;
    }
  }

  async onSearchChange(event: any) {
    const query = event.detail.value?.trim() || '';
    this.searchQuery = query;

    if (!query) {
      this.searchResults = [];
      return;
    }

    this.isLoading = true;

    try {
      const results = await this.cheapSharkService.getDealsByTitle(query);
      this.searchResults = results;
      console.log('Search results for', query, results);
    } catch (err) {
      console.error('Error buscando ofertas', err);
      this.searchResults = [];
    } finally {
      this.isLoading = false;
    }
  }

  get displayedDeals(): any[] {
    return this.searchQuery ? this.searchResults : this.topDeals;
  }
}

