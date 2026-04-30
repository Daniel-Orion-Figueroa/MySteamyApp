import { Component, OnInit } from '@angular/core';
import { Preferences } from '@capacitor/preferences';
import { ModalController } from '@ionic/angular';
import { GameDetailModalComponent } from '../shared/components/game-detail-modal/game-detail-modal.component';

@Component({
  selector: 'app-favorites',
  templateUrl: './favorites.page.html',
  styleUrls: ['./favorites.page.scss'],
})
export class FavoritesPage implements OnInit {
  favoriteGame: any = null;
  isLoading = true;

  constructor(private modalController: ModalController) {}

  async ngOnInit() {
    await this.loadFavorite();
  }

  async loadFavorite() {
    this.isLoading = true;
    try {
      const { value } = await Preferences.get({ key: 'favorite_game' });
      if (value) {
        this.favoriteGame = JSON.parse(value);
      } else {
        this.favoriteGame = null;
      }
    } catch (err) {
      console.error('Error cargando favorito', err);
      this.favoriteGame = null;
    } finally {
      this.isLoading = false;
    }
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
