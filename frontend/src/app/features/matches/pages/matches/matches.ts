
import { Component, computed, DestroyRef, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Params, Router } from '@angular/router';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { TranslocoDirective } from '@jsverse/transloco';
import { QueryParams } from '@/core/api/client/api-client.service';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { Placeholder } from '@/shared/components/placeholder/placeholder';
import { PageResponse } from '@/shared/models/page-response';
import { MatchCard } from '../../components/match-card/match-card';
import { Match } from '../../models/match.model';
import { MatchesService } from '../../matches.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';

const PAGE_SIZE = 12;
const MATCH_SORT = 'kickoffAt,asc';

interface MatchPageSuccess {
  status: 'success';
  page: PageResponse<Match>;
}

type MatchPageState =
  | { status: 'loading' }
  | MatchPageSuccess
  | { status: 'error'; error: unknown };

const emptyPage = (page: number): PageResponse<Match> => ({
  content: [],
  page,
  size: PAGE_SIZE,
  totalElements: 0,
  totalPages: 0,
});

@Component({
  selector: 'app-matches',
  imports: [MatchCard, EmptyMessage, ErrorMessage, Placeholder, TextFieldComponent, TranslocoDirective, ReactiveFormsModule],
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
})
export class Matches {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly matchesService = inject(MatchesService);
  private readonly citiesService = inject(CitiesService);
  private readonly language = inject(LanguageService);
  private readonly retryCount = signal(0);
  private readonly queryParamMap = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  readonly cities = computed(() => this.citiesService.cities());
  
  readonly filters = computed(() => {
    const params = this.queryParamMap();
    const pageValue = params.get('page');
    const parsedPage = pageValue && /^\d+$/.test(pageValue) ? Number(pageValue) : 0;
    const page = Number.isSafeInteger(parsedPage) ? parsedPage : 0;

    return {
      cityId: params.get('cityId') ?? '',
      dateFrom: params.get('dateFrom') ?? '',
      dateTo: params.get('dateTo') ?? '',
      page,
    };
  });
  readonly hasFilters = computed(() => {
    const { cityId, dateFrom, dateTo } = this.filters();
    return Boolean(cityId || dateFrom || dateTo);
  });
  readonly dateRangeInvalid = computed(() => {
    const { dateFrom, dateTo } = this.filters();
    return Boolean(dateFrom && dateTo && dateFrom > dateTo);
  });
  readonly filterForm = new FormGroup({
    dateFrom: new FormControl(this.filters().dateFrom, { nonNullable: true }),
    dateTo: new FormControl(this.filters().dateTo, { nonNullable: true }),
  });

  private readonly request = computed(() => {
    const filters = this.filters();
    const locale = this.language.locale();
    const retry = this.retryCount();
    const params: QueryParams = {
      size: PAGE_SIZE,
      sort: MATCH_SORT,
    };

    if (filters.page > 0) {
      params['page'] = filters.page;
    }
    if (filters.cityId) {
      params['cityId'] = filters.cityId;
    }
    if (filters.dateFrom) {
      params['dateFrom'] = filters.dateFrom;
    }
    if (filters.dateTo) {
      params['dateTo'] = filters.dateTo;
    }

    return {
      params,
      page: filters.page,
      invalidDateRange: this.dateRangeInvalid(),
      locale,
      retry,
    };
  });

  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ params, page, invalidDateRange }) => {
        if (invalidDateRange) {
          return of<MatchPageState>({ status: 'success', page: emptyPage(page) });
        }

        return this.matchesService.getPage(params).pipe(
          map((response: PageResponse<Match>): MatchPageState => ({ status: 'success', page: response })),
          startWith<MatchPageState>({ status: 'loading' }),
          catchError((error: unknown) =>
            of<MatchPageState>({ status: 'error', error }),
          ),
        );
      }),
    ),
    { initialValue: { status: 'loading' } as MatchPageState },
  );

  readonly isLoading = computed(() => this.state().status === 'loading');
  readonly pageResponse = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.page : null;
  });
  readonly matches = computed(() =>
    [...(this.pageResponse()?.content ?? [])].sort((first, second) =>
      first.kickoffAt.localeCompare(second.kickoffAt),
    ),
  );
  
  readonly skeletons = Array.from({ length: 6 });
  readonly filtersOpen = signal(this.hasFilters());
  readonly retry = () => this.retryCount.update((count) => count + 1);

  toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  constructor() {
    effect(() => {
      const filters = this.filters();
      this.filterForm.patchValue({
        dateFrom: filters.dateFrom,
        dateTo: filters.dateTo,
      }, { emitEvent: false });
    });

    this.filterForm.controls.dateFrom.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => this.updateFilters({ dateFrom: value || null }));

    this.filterForm.controls.dateTo.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => this.updateFilters({ dateTo: value || null }));
  }

  onCityChange(event: Event): void {
    const target = event.target;
    if (target instanceof HTMLSelectElement) {
      this.updateFilters({ cityId: target.value || null });
    }
  }

  clearFilters(): void {
    this.updateFilters({ cityId: null, dateFrom: null, dateTo: null });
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
