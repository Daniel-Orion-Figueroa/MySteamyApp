import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { IonicModule } from '@ionic/angular';
import { GameDetailModalComponent } from './components/game-detail-modal/game-detail-modal.component';

@NgModule({
  declarations: [GameDetailModalComponent],
  imports: [
    CommonModule,
    IonicModule
  ],
  exports: [GameDetailModalComponent]
})
export class SharedModule {}