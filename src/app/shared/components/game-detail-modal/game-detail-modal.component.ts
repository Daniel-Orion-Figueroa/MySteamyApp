import { Component, Input, OnInit } from '@angular/core';
import { Browser } from '@capacitor/browser';
import { Preferences } from '@capacitor/preferences';
import { ModalController } from '@ionic/angular';

@Component({
  selector: 'app-game-detail-modal',
  templateUrl: './game-detail-modal.component.html',
  styleUrls: ['./game-detail-modal.component.scss'],
  standalone: false,
})
export class GameDetailModalComponent implements OnInit {
  @Input() game: any;
  favoriteSaved = false;

  constructor(private modalController: ModalController) {}

  ngOnInit() {
    console.log('Modal game data:', this.game);
    this.loadFavorite();
  }

  private async loadFavorite() {
    try {
      const { value } = await Preferences.get({ key: 'favorite_game' });
      if (!value) {
        this.favoriteSaved = false;
        return;
      }

      const storedGame = JSON.parse(value);
      this.favoriteSaved = storedGame?.dealID === this.game?.dealID;
    } catch (err) {
      console.error('Error cargando favorito', err);
      this.favoriteSaved = false;
    }
  }

  async saveFavorite() {
    if (!this.game) {
      return;
    }

    try {
      await Preferences.set({
        key: 'favorite_game',
        value: JSON.stringify(this.game)
      });
      this.favoriteSaved = true;
    } catch (err) {
      console.error('Error guardando favorito', err);
      alert('No se pudo guardar el favorito');
    }
  }

  closeModal() {
    this.modalController.dismiss();
  }

  async openDeal() {
    if (this.game?.dealID) {
      const dealUrl = `https://www.cheapshark.com/redirect?dealID=${this.game.dealID}`;
      try {
        await Browser.open({ url: dealUrl });
      } catch (err) {
        console.error('Error abriendo navegador', err);
        alert('No se pudo abrir el enlace');
      }
    }
  }
}
