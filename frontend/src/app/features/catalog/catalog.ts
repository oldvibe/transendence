import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpClient, HttpParams } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Subscription } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';

/**
 * Card fields shared by the hotel, place and transport list DTOs.
 * Each category only fills some of them (e.g. `pricePerNight` for hotels,
 * `mode` and `price` for transport).
 */
interface CatalogEntry {
  id: string;
  name: string;
  address?: string;
  description?: string;
  type?: string;
  mode?: string;
  price?: number;
  pricePerNight?: number;
  imageUrl?: string | null;
}

/** Catalog categories browsed by this page; each one is also its API path under `/api/v1/`. */
type Category = 'hotels' | 'transport' | 'places';

const CATEGORIES: readonly Category[] = ['hotels', 'transport', 'places'];

/** Cards per page of results. */
const PAGE_SIZE = 9;

/**
 * Generic catalog browser for hotels, places and transport, with a city filter
 * and pagination. The route can preselect the category (`data.category`) and
 * the city (`?cityId=`).
 */
@Component({ selector: 'app-catalog', imports: [FormsModule, RouterLink, TranslocoDirective], templateUrl: './catalog.html' })
export class Catalog implements OnInit {
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);
  private language = inject(LanguageService);
  private destroyRef = inject(DestroyRef);
  private searchRequest?: Subscription;

  cities = signal<City[]>([]);
  result = signal<PageResponse<CatalogEntry> | null>(null);
  error = signal(false);
  loading = signal(false);

  category: Category = 'hotels';
  cityId = '';
  page = 0;

  /** Applies the route's category and city, loads the city filter options, then runs the first search. */
  ngOnInit(): void {
    const routeCategory = this.route.snapshot.data['category'];
    if (CATEGORIES.includes(routeCategory)) {
      this.category = routeCategory;
    }
    this.cityId = this.route.snapshot.queryParamMap.get('cityId') ?? '';
    this.loadCities();
    this.search();
  }

  /**
   * Fetches one page of the selected category, sorted by name, in the current language.
   * A newer search cancels the previous request so a slow, older response can never
   * replace the newer results.
   */
  search(page = 0): void {
    this.searchRequest?.unsubscribe();
    this.page = page;
    this.loading.set(true);
    this.error.set(false);
    let params = new HttpParams()
      .set('page', page)
      .set('size', PAGE_SIZE)
      .set('sort', 'name,asc')
      .set('lang', this.language.locale());
    if (this.cityId) params = params.set('cityId', this.cityId);
    this.searchRequest = this.http.get<PageResponse<CatalogEntry>>(`/api/v1/${this.category}`, { params })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: result => { this.result.set(result); this.loading.set(false); },
        error: () => { this.error.set(true); this.loading.set(false); },
      });
  }

  /** Loads up to 100 host cities (all of them) for the city filter. */
  private loadCities(): void {
    this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } })
      .subscribe({ next: page => this.cities.set(page.content), error: () => this.error.set(true) });
  }
}
