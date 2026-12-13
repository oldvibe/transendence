import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Subscription } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { City } from '../cities/city.model';
import { PageResponse } from '@/shared/models/page-response';

/** Fields of the restaurant list DTO shown on a result card. */
interface Restaurant {
  id: string;
  name: string;
  cuisine: string;
  priceRange: string;
  ratingAvg: number | null;
  address: string;
  imageUrl: string | null;
}

/** Cards per page of results. */
const PAGE_SIZE = 6;

/** Cuisine codes accepted by `GET /api/v1/restaurants?cuisine=` (backend `Cuisine` enum). */
const CUISINES = ['MOROCCAN', 'MEDITERRANEAN', 'SEAFOOD', 'INTERNATIONAL', 'FAST_FOOD', 'CAFE'] as const;

/**
 * Restaurant search page: name search (also matches the translated name),
 * city, cuisine and minimum-rating filters, sorting and pagination.
 * `?cityId=` preselects the city.
 */
@Component({ selector: 'app-restaurants', imports: [FormsModule, TranslocoDirective], templateUrl: './restaurants.html' })
export class Restaurants implements OnInit {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private searchRequest?: Subscription;

  readonly cuisines = CUISINES;
  cities = signal<City[]>([]);
  result = signal<PageResponse<Restaurant> | null>(null);
  loading = signal(false);
  error = signal(false);

  text = '';
  cityId = '';
  cuisine = '';
  minRating = '';
  sort = 'name,asc';
  page = 0;

  /** Applies `?cityId=`, loads the city filter options, then runs the first search. */
  ngOnInit(): void {
    this.cityId = this.route.snapshot.queryParamMap.get('cityId') ?? '';
    this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } })
      .subscribe({ next: page => this.cities.set(page.content), error: () => this.error.set(true) });
    this.search();
  }

  /**
   * Fetches one page with the current filters. Empty filters (and a blank
   * search) are left out of the request. A newer search cancels the previous
   * request so an older response can never replace newer results.
   */
  search(page = 0): void {
    this.searchRequest?.unsubscribe();
    this.page = page;
    this.loading.set(true);
    this.error.set(false);
    let params = new HttpParams()
      .set('page', page)
      .set('size', PAGE_SIZE)
      .set('sort', this.sort)
      .set('lang', this.language.locale());
    const searchText = this.text.trim();
    if (searchText) params = params.set('search', searchText);
    if (this.cityId) params = params.set('cityId', this.cityId);
    if (this.cuisine) params = params.set('cuisine', this.cuisine);
    if (this.minRating !== '') params = params.set('minRating', this.minRating);
    this.searchRequest = this.http.get<PageResponse<Restaurant>>('/api/v1/restaurants', { params })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: result => { this.result.set(result); this.loading.set(false); },
        error: () => { this.error.set(true); this.loading.set(false); },
      });
  }
}
