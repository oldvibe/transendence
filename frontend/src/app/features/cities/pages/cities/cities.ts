import { Component, inject, signal } from '@angular/core';
import { ApiClient } from '@/core/api/client/api-client.service';
import { CityCard } from '@/features/cities/components/city-card/city-card';
import { City } from '../../city.model';
import { PageResponse } from '@/shared/models/page-response';
import { API_CONFIG } from '@/core/api/api.config';

@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
  imports: [CityCard]
})

const CITIES_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.CITIES}`;

export class Cities {
  private readonly apiClient = inject(ApiClient);
  readonly cities = signal<City[]>([]);

  loadCities() {
    this.apiClient.get<PageResponse<City>>(CITIES_ENDPOINT, { page: 0, size: 10 }).subscribe({
      next: (response) => {
        this.cities.set(response.content);
      },
      error: (error) => {
        console.error('Error fetching cities:', error);
      }
    });

}
}