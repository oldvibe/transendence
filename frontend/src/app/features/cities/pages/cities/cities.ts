import { Component, effect, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CityCard } from '@/features/cities/components/city-card/city-card';
import { API_CONFIG } from '@/core/api/api.config';
import { City } from '../../city.model';

@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
  imports: [CityCard]
})

export class Cities {
  private readonly http = inject(HttpClient);
  readonly cities = signal<City[]>([]);

  constructor() {
    effect(() => {
      this.http.get<City[]>(API_CONFIG.CITIES).subscribe({
        next: (cities) => this.cities.set(cities),
      });
    });
  }
}
