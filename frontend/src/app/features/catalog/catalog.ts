import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';
import { Subscription } from 'rxjs';

interface CatalogEntry {
  id: string;
  name: string;
  address?: string | null;
  description?: string | null;
  type?: string;
  mode?: string;
  price?: number | null;
  pricePerNight?: number | null;
  stars?: number | null;
  ratingAvg?: number | null;
  imageUrl?: string | null;
}
type Category = 'hotels' | 'transport' | 'places';
const CITIES_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.CITIES}`;
const CATEGORY_ENDPOINTS: Record<Category, string> = {
  hotels: `${API_CONFIG.BASE_URL}${API_CONFIG.HOTELS}`,
  places: `${API_CONFIG.BASE_URL}${API_CONFIG.PLACES}`,
  transport: `${API_CONFIG.BASE_URL}${API_CONFIG.TRANSPORT}`,
};

@Component({
  selector: 'app-catalog',
  imports: [FormsModule, RouterLink, TranslocoDirective],
  templateUrl: './catalog.html',
})
export class Catalog implements OnInit {
  private readonly apiClient = inject(ApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private searchRequest?: Subscription;

  readonly cities = signal<City[]>([]);
  readonly result = signal<PageResponse<CatalogEntry> | null>(null);
  readonly error = signal(false);
  readonly citiesError = signal(false);
  readonly loading = signal(false);
  category: Category = 'hotels';
  cityId = '';
  page = 0;

  ngOnInit(): void {
    const category = this.route.snapshot.data['category'];
    if (category === 'hotels' || category === 'places' || category === 'transport') {
      this.category = category;
    }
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

    const params: QueryParams = { page, size: 9, sort: 'name,asc' };
    if (this.cityId) {
      params['cityId'] = this.cityId;
    }

    this.searchRequest = this.apiClient.get<PageResponse<CatalogEntry>>(
      CATEGORY_ENDPOINTS[this.category],
      params,
    )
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
