import { Component, computed, DestroyRef, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Params, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { catchError, debounceTime, distinctUntilChanged, map, of, startWith, Subject, switchMap } from 'rxjs';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { City } from '@/features/cities/city.model';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { PageResponse } from '@/shared/models/page-response';

interface Restaurant {
  id: string;
  name: string;
  cuisine: string;
  priceRange: string;
  ratingAvg: number | null;
  address: string | null;
  distanceToStadiumKm: number | null;
  imageUrl: string | null;
}

interface RestaurantsState {
  status: 'loading' | 'success' | 'error';
  page: PageResponse<Restaurant> | null;
}

const PAGE_SIZE = 6;
const RESTAURANTS_ENDPOINT = `${API_CONFIG.BASE_URL}${API_CONFIG.RESTAURANTS}`;
const DEFAULT_SORT = 'name,asc';
const CUISINES = ['MOROCCAN', 'MEDITERRANEAN', 'SEAFOOD', 'INTERNATIONAL', 'FAST_FOOD', 'CAFE'] as const;
const SORT_VALUES = ['name,asc', 'ratingAvg,desc', 'distanceToStadiumKm,asc'] as const;
const RATING_VALUES = ['3.5', '4.0', '4.5'] as const;
const RATING_LABEL_KEYS: Record<string, string> = {
  '3.5': 'restaurantsPage.rating35',
  '4.0': 'restaurantsPage.rating40',
  '4.5': 'restaurantsPage.rating45',
};

@Component({
  selector: 'app-restaurants',
  imports: [EmptyMessage, ErrorMessage, TranslocoDirective],
  templateUrl: './restaurants.html',
})
export class Restaurants {
  private readonly apiClient = inject(ApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly language = inject(LanguageService);
  private readonly citiesService = inject(CitiesService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly retryCount = signal(0);
  private readonly searchChanges = new Subject<string>();

  private readonly queryParamMap = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  readonly cities = computed<City[]>(() => this.citiesService.cities());
  readonly cuisines = CUISINES;
  readonly sortValues = SORT_VALUES;
  readonly ratingValues = RATING_VALUES;
  readonly searchText = signal('');

  readonly filters = computed(() => {
    const params = this.queryParamMap();
    const pageValue = params.get('page');
    const parsedPage = pageValue && /^\d+$/.test(pageValue) ? Number(pageValue) : 0;
    const page = Number.isSafeInteger(parsedPage) ? parsedPage : 0;
    const cuisine = params.get('cuisine') ?? '';
    const minRating = params.get('minRating') ?? '';
    const sort = params.get('sort') ?? DEFAULT_SORT;

    return {
      cityId: params.get('cityId') ?? '',
      search: (params.get('search') ?? '').trim(),
      cuisine: (CUISINES as readonly string[]).includes(cuisine) ? cuisine : '',
      minRating: (RATING_VALUES as readonly string[]).includes(minRating) ? minRating : '',
      sort: (SORT_VALUES as readonly string[]).includes(sort) ? sort : DEFAULT_SORT,
      page,
    };
  });
  readonly hasFilters = computed(() => {
    const { cityId, search, cuisine, minRating, sort } = this.filters();
    return Boolean(cityId || search || cuisine || minRating || sort !== DEFAULT_SORT);
  });

  private readonly request = computed(() => {
    const filters = this.filters();
    const params: QueryParams = { page: filters.page, size: PAGE_SIZE, sort: filters.sort };

    if (filters.cityId) {
      params['cityId'] = filters.cityId;
    }
    if (filters.search) {
      params['search'] = filters.search;
    }
    if (filters.cuisine) {
      params['cuisine'] = filters.cuisine;
    }
    if (filters.minRating) {
      params['minRating'] = filters.minRating;
    }

    return {
      params,
      locale: this.language.locale(),
      retry: this.retryCount(),
    };
  });

  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ params }) =>
        this.apiClient.get<PageResponse<Restaurant>>(RESTAURANTS_ENDPOINT, params).pipe(
          map((page): RestaurantsState => ({ status: 'success', page })),
          startWith<RestaurantsState>({ status: 'loading', page: null }),
          catchError(() => of<RestaurantsState>({ status: 'error', page: null })),
        ),
      ),
    ),
    { initialValue: { status: 'loading', page: null } as RestaurantsState },
  );
  readonly result = computed(() => this.state().page);
  readonly loading = computed(() => this.state().status === 'loading');
  readonly error = computed(() => this.state().status === 'error');
  readonly skeletons = Array.from({ length: PAGE_SIZE });

  readonly retry = () => this.retryCount.update((count) => count + 1);

  constructor() {
    effect(() => this.searchText.set(this.filters().search));

    this.searchChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => this.updateFilters({ search: value.trim() || null }));
  }

  onSearchInput(event: Event): void {
    const target = event.target;
    if (target instanceof HTMLInputElement) {
      this.searchText.set(target.value);
      this.searchChanges.next(target.value);
    }
  }

  onSelect(event: Event, key: 'cityId' | 'cuisine' | 'minRating' | 'sort'): void {
    const target = event.target;
    if (target instanceof HTMLSelectElement) {
      this.updateFilters({ [key]: target.value || null });
    }
  }

  ratingLabelKey(value: string): string {
    return RATING_LABEL_KEYS[value] ?? 'restaurantsPage.rating35';
  }

  ratingText(value: number): string {
    return new Intl.NumberFormat(this.language.locale(), {
      minimumFractionDigits: 1,
      maximumFractionDigits: 1,
    }).format(value);
  }

  distanceText(value: number): string {
    return new Intl.NumberFormat(this.language.locale(), {
      minimumFractionDigits: 1,
      maximumFractionDigits: 1,
    }).format(value);
  }

  clearFilters(): void {
    this.updateFilters({ cityId: null, search: null, cuisine: null, minRating: null, sort: null, page: null });
  }

  goToPage(page: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: page > 0 ? page : null },
      queryParamsHandling: 'merge',
    });
  }

  private updateFilters(queryParams: Params): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ...queryParams, page: null },
      queryParamsHandling: 'merge',
    });
  }
}
