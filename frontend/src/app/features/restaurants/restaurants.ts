import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { City } from '../cities/city.model';
import { PageResponse } from '@/shared/models/page-response';
import { Subscription } from 'rxjs';

interface Restaurant {
  id: string;
  name: string;
  cuisine: string;
  priceRange: string;
  ratingAvg: number | null;
  address: string | null;
  imageUrl: string | null;
}

const CITIES_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.CITIES}`;
const RESTAURANTS_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.RESTAURANTS}`;

@Component({ selector: 'app-restaurants', imports: [FormsModule, TranslocoDirective], templateUrl: './restaurants.html' })
export class Restaurants implements OnInit {
  private readonly apiClient = inject(ApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private searchRequest?: Subscription;

  readonly cities = signal<City[]>([]);
  readonly result = signal<PageResponse<Restaurant> | null>(null);
  readonly loading = signal(false);
  readonly error = signal(false);
  readonly citiesError = signal(false);
  text = '';
  cityId = '';
  cuisine = '';
  minRating = '';
  sort = 'name,asc';
  page = 0;

  ngOnInit(): void {
    this.cityId = this.route.snapshot.queryParamMap.get('cityId') ?? '';
    this.apiClient.get<PageResponse<City>>(CITIES_ENDPOINT, { size: 100 })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (page) => this.cities.set(page.content),
        error: () => this.citiesError.set(true),
      });
    this.search();
  }

  search(page = 0): void {
    this.searchRequest?.unsubscribe();
    this.page = page;
    this.loading.set(true);
    this.error.set(false);
    const params: QueryParams = { page, size: 6, sort: this.sort };
    const search = this.text.trim();
    if (search) params['search'] = search;
    if (this.cityId) params['cityId'] = this.cityId;
    if (this.cuisine) params['cuisine'] = this.cuisine;
    if (this.minRating !== '') params['minRating'] = Number(this.minRating);

    this.searchRequest = this.apiClient.get<PageResponse<Restaurant>>(RESTAURANTS_ENDPOINT, params)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.result.set(result);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }
}
