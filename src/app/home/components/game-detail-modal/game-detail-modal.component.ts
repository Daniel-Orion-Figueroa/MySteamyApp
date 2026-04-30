import { Component, Input, OnInit } from '@angular/core';
import { Browser } from '@capacitor/browser';
import { ModalController } from '@ionic/angular';

@Component({
  selector: 'app-game-detail-modal',
  templateUrl: './game-detail-modal.component.html',
  styleUrls: ['./game-detail-modal.component.scss'],
  standalone: false,
})
export class GameDetailModalComponent implements OnInit {
  @Input() game: any;

  constructor(private modalController: ModalController) {}

  ngOnInit() {
    console.log('Modal game data:', this.game);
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
