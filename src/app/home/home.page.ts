import { Component, OnInit } from '@angular/core';
import { ModalController } from '@ionic/angular';
import { CheapSharkService } from '../services/cheapshark.service';
import { GameDetailModalComponent } from '../shared/components/game-detail-modal/game-detail-modal.component';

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

  constructor(
    private cheapSharkService: CheapSharkService,
    private modalController: ModalController
  ) {}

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

  async openGameDetail(game: any) {
    const modal = await this.modalController.create({
      component: GameDetailModalComponent,
      componentProps: {
        game: game
      }
    });
    await modal.present();
  }
}

