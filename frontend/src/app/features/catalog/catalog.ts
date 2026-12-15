import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { APP_ROUTES } from '@/app-routes';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { City } from '@/features/cities/city.model';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { PageResponse } from '@/shared/models/page-response';
import { googleMapsUrl } from '@/shared/utils/google-maps-url';

/**
 * Card fields shared by the hotel, place and transport lists. Each category fills only
 * some of them (e.g. `pricePerNight` for hotels, `mode` and `price` for transport).
 */
export interface CatalogEntry {
  id: string;
  name: string;
  address?: string | null;
  description?: string | null;
  type?: string | null;
  mode?: string | null;
  price?: number | null;
  pricePerNight?: number | null;
  stars?: number | null;
  ratingAvg?: number | null;
  lat?: number | null;
  lon?: number | null;
  distanceToStadiumKm?: number | null;
  imageUrl?: string | null;
}

export type Category = 'hotels' | 'places' | 'transport';

interface CatalogState {
  status: 'loading' | 'success' | 'error';
  page: PageResponse<CatalogEntry> | null;
}

const PAGE_SIZE = 9;
const CATEGORIES: readonly Category[] = ['hotels', 'places', 'transport'];

const CATEGORY_ENDPOINTS: Record<Category, string> = {
  hotels: `${API_CONFIG.BASE_URL}${API_CONFIG.HOTELS}`,
  places: `${API_CONFIG.BASE_URL}${API_CONFIG.PLACES}`,
  transport: `${API_CONFIG.BASE_URL}${API_CONFIG.TRANSPORT}`,
};
const DEFAULT_SORT = 'name,asc';
const SORT_OPTIONS: Record<Category, readonly string[]> = {
  // No price or rating order: the catalog has no sourced value for them.
  hotels: ['name,asc', 'stars,desc', 'distanceToStadiumKm,asc'],
  places: [DEFAULT_SORT],
  transport: [DEFAULT_SORT],
};
const TYPE_VALUES: Record<Category, readonly string[]> = {
  hotels: ['HOTEL', 'RIAD', 'APARTMENT', 'HOSTEL'],
  places: ['ATTRACTION', 'FAN_ZONE', 'EVENT', 'STATION'],
  transport: ['TRAM', 'BUS', 'TRAIN', 'TAXI', 'WALKING'],
};
const PLACE_ICONS: Record<string, string> = {
  ATTRACTION: 'photo_camera',
  FAN_ZONE: 'celebration',
  EVENT: 'event',
  STATION: 'train',
};
const TRANSPORT_ICONS: Record<string, string> = {
  TRAM: 'tram',
  BUS: 'directions_bus',
  TRAIN: 'train',
  TAXI: 'local_taxi',
  WALKING: 'directions_walk',
};

/** Narrows the route's `data.category` to a known category. */
function isCategory(value: unknown): value is Category {
  return typeof value === 'string' && (CATEGORIES as readonly string[]).includes(value);
}

/**
 * Catalog browser for hotels, places and transport. The route selects the category;
 * city, type, sort and page come from the URL, and invalid values fall back to defaults.
 */
@Component({
  selector: 'app-catalog',
  imports: [DecimalPipe, EmptyMessage, ErrorMessage, RouterLink, TranslocoDirective],
  templateUrl: './catalog.html',
})
export class Catalog {
  private readonly apiClient = inject(ApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly language = inject(LanguageService);
  private readonly citiesService = inject(CitiesService);
  private readonly retryCount = signal(0);

  private readonly routeData = toSignal(this.route.data, { initialValue: this.route.snapshot.data });
  private readonly queryParamMap = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  readonly googleMapsUrl = googleMapsUrl;
  readonly categories = CATEGORIES;
  readonly cities = computed<City[]>(() => this.citiesService.cities());
  readonly category = computed<Category>(() => {
    const category = this.routeData()['category'];
    return isCategory(category) ? category : 'hotels';
  });
  readonly tabRoutes: Record<Category, string> = {
    hotels: APP_ROUTES.hotels,
    places: APP_ROUTES.places,
    transport: APP_ROUTES.transport,
  };
  readonly typeValues = computed(() => TYPE_VALUES[this.category()]);
  readonly sortValues = computed(() => SORT_OPTIONS[this.category()]);

  readonly filters = computed(() => {
    const params = this.queryParamMap();
    const category = this.category();
    const pageValue = params.get('page');
    const parsedPage = pageValue && /^\d+$/.test(pageValue) ? Number(pageValue) : 0;
    const page = Number.isSafeInteger(parsedPage) ? parsedPage : 0;
    const type = params.get('type') ?? '';
    const sortValue = params.get('sort') ?? DEFAULT_SORT;

    return {
      cityId: params.get('cityId') ?? '',
      type: TYPE_VALUES[category].includes(type) ? type : '',
      sort: SORT_OPTIONS[category].includes(sortValue) ? sortValue : DEFAULT_SORT,
      page,
    };
  });
  readonly hasFilters = computed(() => {
    const { cityId, type, sort } = this.filters();
    return Boolean(cityId || type || sort !== DEFAULT_SORT);
  });

  private readonly request = computed(() => {
    const category = this.category();
    const filters = this.filters();
    const params: QueryParams = { page: filters.page, size: PAGE_SIZE, sort: filters.sort };

    if (filters.cityId) {
      params['cityId'] = filters.cityId;
    }
    if (filters.type) {
      params[category === 'transport' ? 'mode' : 'type'] = filters.type;
    }

    return {
      category,
      params,
      locale: this.language.locale(),
      retry: this.retryCount(),
    };
  });

  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ category, params }) =>
        this.apiClient.get<PageResponse<CatalogEntry>>(CATEGORY_ENDPOINTS[category], params).pipe(
          map((page): CatalogState => ({ status: 'success', page })),
          startWith<CatalogState>({ status: 'loading', page: null }),
          catchError(() => of<CatalogState>({ status: 'error', page: null })),
        ),
      ),
    ),
    { initialValue: { status: 'loading', page: null } as CatalogState },
  );
  readonly result = computed(() => this.state().page);
  readonly loading = computed(() => this.state().status === 'loading');
  readonly error = computed(() => this.state().status === 'error');
  readonly skeletons = Array.from({ length: PAGE_SIZE });

  /** Repeats the current request after an error. */
  readonly retry = () => this.retryCount.update((count) => count + 1);

  /** Keeps the selected city when switching category; type and sort are category-specific and dropped. */
  tabLinkParams(): Params {
    const cityId = this.filters().cityId;
    return cityId ? { cityId } : {};
  }

  /** Button classes for a category tab, highlighting the current one. */
  tabClass(category: Category): string {
    return `am-btn am-btn-sm no-underline ${category === this.category() ? 'am-btn-primary' : 'am-btn-ghost'}`;
  }

  /** Applies a filter dropdown change; the empty option removes that filter. */
  onSelect(event: Event, key: 'cityId' | 'type' | 'sort'): void {
    const target = event.target;
    if (target instanceof HTMLSelectElement) {
      this.updateFilters({ [key]: target.value || null });
    }
  }

  /** Removes every filter, including the sort order. */
  clearFilters(): void {
    this.updateFilters({ cityId: null, type: null, sort: null, page: null });
  }

  /** Opens a result page (zero-based) through the URL; the first page keeps a clean URL without `page`. */
  goToPage(page: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: page > 0 ? page : null },
      queryParamsHandling: 'merge',
    });
  }

  /** Material icon for a place type, with a generic pin for unknown types. */
  placeIcon(type: string | null | undefined): string {
    return (type && PLACE_ICONS[type]) || 'place';
  }

  /** Material icon for a transport mode, with a generic icon for unknown modes. */
  transportIcon(mode: string | null | undefined): string {
    return (mode && TRANSPORT_ICONS[mode]) || 'directions_transit';
  }

  /**
   * Merges filter changes into the URL (null removes a parameter) and returns to the first page.
   * The URL is the single source of truth: changing it triggers the new search.
   */
  private updateFilters(queryParams: Params): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ...queryParams, page: null },
      queryParamsHandling: 'merge',
    });
  }
}
