import { DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { catchError, debounceTime, map, of, startWith, Subject, switchMap } from 'rxjs';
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
import { TranslocoService } from '@jsverse/transloco';

export interface CatalogEntry {
  id: string;
  name: string;
  address?: string | null;
  description?: string | null;
  type?: string | null;
  cuisine?: string | null;
  distanceToStadiumKm?: number | null;
  priceRange?: string | null;
  mode?: string | null;
  price?: number | null;
  pricePerNight?: number | null;
  stars?: number | null;
  ratingAvg?: number | null;
  lat?: number | null;
  lon?: number | null;
  imageUrl?: string | null;
}

export type Category = 'hotels' | 'places' | 'transport' | 'restaurants';

const ERROR_MESSAGES: Record<Category, string> = {
  hotels: 'catalogPage.errors.titles.hotels',
  places: 'catalogPage.errors.titles.places',
  transport: 'catalogPage.errors.titles.transport',
  restaurants: 'catalogPage.errors.titles.restaurants',
};

const ERROR_DESCRIPTIONS: Record<Category, string> = {
  hotels: 'catalogPage.errors.descriptions.hotels',
  places: 'catalogPage.errors.descriptions.places',
  transport: 'catalogPage.errors.descriptions.transport',
  restaurants: 'catalogPage.errors.descriptions.restaurants',
};



interface CatalogState {
  status: 'loading' | 'success' | 'error';
  page: PageResponse<CatalogEntry> | null;
}

const PAGE_SIZE = 9;
const CATEGORIES: readonly Category[] = ['hotels', 'places', 'transport', 'restaurants'];

const CATEGORY_ENDPOINTS: Record<Category, string> = {
  hotels: `${API_CONFIG.BASE_URL}${API_CONFIG.HOTELS}`,
  places: `${API_CONFIG.BASE_URL}${API_CONFIG.PLACES}`,
  transport: `${API_CONFIG.BASE_URL}${API_CONFIG.TRANSPORT}`,
  restaurants: `${API_CONFIG.BASE_URL}${API_CONFIG.RESTAURANTS}`,
};

const DEFAULT_SORT = 'name,asc';

const SORT_OPTIONS: Record<Category, readonly string[]> = {
  // Only orders the API accepts (RestaurantController.SORT_ALIASES); others are answered with a 400.
  restaurants: ['name,asc', 'distanceToStadiumKm,asc'],
  hotels: ['name,asc', 'stars,desc', 'distanceToStadiumKm,asc'],
  places: [DEFAULT_SORT],
  transport: ['name,asc', 'price,asc', 'price,desc'],
};

const TYPE_VALUES: Record<Category, readonly string[]> = {
  hotels: ['HOTEL', 'RIAD', 'APARTMENT', 'HOSTEL'],
  places: ['ATTRACTION', 'FAN_ZONE', 'EVENT', 'STATION'],
  transport: ['TRAM', 'BUS', 'TRAIN', 'TAXI', 'WALKING'],
  restaurants: ['MOROCCAN', 'MEDITERRANEAN', 'SEAFOOD', 'INTERNATIONAL', 'FAST_FOOD', 'CAFE'],
};

/** Categories whose API endpoint can search by name. */
const SEARCHABLE: readonly Category[] = ['restaurants'];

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
  private readonly transloco = inject(TranslocoService);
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
    restaurants: APP_ROUTES.restaurants,
  };

  readonly typeValues = computed(() => TYPE_VALUES[this.category()]);
  readonly sortValues = computed(() => SORT_OPTIONS[this.category()]);
  readonly searchable = computed(() => SEARCHABLE.includes(this.category()));
  readonly searchText = signal('');
  private readonly searchChanges = new Subject<string>();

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
      search: this.searchable() ? (params.get('search') ?? '').trim() : '',
      sort: SORT_OPTIONS[category].includes(sortValue) ? sortValue : DEFAULT_SORT,
      page,
    };
  });

  readonly hasFilters = computed(() => {
    const { cityId, type, search, sort } = this.filters();
    return Boolean(cityId || type || search || sort !== DEFAULT_SORT);
  });

  private readonly request = computed(() => {
    const category = this.category();
    const filters = this.filters();
    const params: QueryParams = { page: filters.page, size: PAGE_SIZE, sort: filters.sort };

    if (filters.cityId) {
      params['cityId'] = filters.cityId;
    }
    if (filters.type) {
      params[category === 'transport' ? 'mode' : category === 'restaurants' ? 'cuisine' : 'type'] = filters.type;
    }
    if (filters.search) {
      params['search'] = filters.search;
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

  /** Keeps the search box in sync with the URL, and searches 300 ms after the last keystroke. */
  constructor() {
    effect(() => {
      const search = this.filters().search;
      // The URL holds trimmed text: leave a space that is still being typed alone.
      if (untracked(this.searchText).trim() !== search) {
        this.searchText.set(search);
      }
    });

    this.searchChanges
      .pipe(debounceTime(300), takeUntilDestroyed())
      .subscribe((value) => this.updateFilters({ search: value.trim() || null }));
  }

  /** Shows typed text immediately and queues it for the debounced search. */
  onSearchInput(event: Event): void {
    const target = event.target;
    if (target instanceof HTMLInputElement) {
      this.searchText.set(target.value);
      this.searchChanges.next(target.value);
    }
  }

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

  clearFilters(): void {
    this.updateFilters({ cityId: null, type: null, search: null, sort: null, page: null });
  }

  goToPage(page: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: page > 0 ? page : null },
      queryParamsHandling: 'merge',
    });
  }

  restaurantText(value: number): string {
    return new Intl.NumberFormat(this.language.locale(), {
      minimumFractionDigits: 1,
      maximumFractionDigits: 1,
    }).format(value);
  }

  placeIcon(type: string | null | undefined): string {
    return (type && PLACE_ICONS[type]) || 'place';
  }

  transportIcon(mode: string | null | undefined): string {
    return (mode && TRANSPORT_ICONS[mode]) || 'directions_transit';
  }

  private updateFilters(queryParams: Params): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ...queryParams, page: null },
      queryParamsHandling: 'merge',
    });
  }

  titleError(): string {
    return this.transloco.translate(ERROR_MESSAGES[this.category()]);
  }

  descriptionError(): string {
    return this.transloco.translate(ERROR_DESCRIPTIONS[this.category()]);
  }

  readonly getSortKey = (sort: string): string =>{
    return sort.split(',')[0];
  }
}
