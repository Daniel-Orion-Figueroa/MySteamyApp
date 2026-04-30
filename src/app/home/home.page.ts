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
}

