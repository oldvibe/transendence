import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Dialog } from '@angular/cdk/dialog';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { NotificationService } from '@/core/services/notification.service';
import { Badge } from '@/shared/components/badge/badge';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { PageResponse } from '@/shared/models/page-response';
import { TripSummary } from '../../models/trip.model';
import { formatTripDate, formatTripRange } from '../../trip-dates';
import { TripsApi } from '../../trips-api.service';

type TripsState =
  | { status: 'loading' | 'error'; page: null }
  | { status: 'success'; page: PageResponse<TripSummary> };

const PAGE_SIZE = 9;

@Component({
  selector: 'app-trips',
  imports: [Badge, EmptyMessage, ErrorMessage, RouterLink, TranslocoDirective],
  templateUrl: './trips.html',
  styleUrl: './trips.scss',
})
export class Trips {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  private readonly dialog = inject(Dialog);
  private readonly notifications = inject(NotificationService);
  private readonly retryCount = signal(0);

  private readonly queryParamMap = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  readonly createUrl = APP_ROUTES.tripsNew;
  readonly skeletons = Array.from({ length: PAGE_SIZE });
  readonly page = computed(() => {
    const value = this.queryParamMap().get('page');
    const parsed = value && /^\d+$/.test(value) ? Number(value) : 0;
    return Number.isSafeInteger(parsed) ? parsed : 0;
  });

  private readonly request = computed(() => ({
    page: this.page(),
    locale: this.language.locale(),
    retry: this.retryCount(),
  }));

  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ page }) =>
        this.api.list(page, PAGE_SIZE).pipe(
          map((result): TripsState => ({ status: 'success', page: result })),
          startWith<TripsState>({ status: 'loading', page: null }),
          catchError(() => of<TripsState>({ status: 'error', page: null })),
        ),
      ),
    ),
    { initialValue: { status: 'loading', page: null } as TripsState },
  );
  readonly result = computed(() => this.state().page);
  readonly loading = computed(() => this.state().status === 'loading');
  readonly error = computed(() => this.state().status === 'error');
  /** Reloads the current page, after an error or a deletion. */
  readonly retry = () => this.retryCount.update((count) => count + 1);

  /** Link to the trip page. */
  tripUrl(tripId: string): string {
    return APP_ROUTES.tripDetail(tripId);
  }

  /** Link to the edit form. */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Localized date range of a trip card. */
  dateRange(trip: TripSummary): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Localized day of the trip's first saved match (UTC calendar day). */
  kickoffDate(kickoffAt: string): string {
    return formatTripDate(kickoffAt.slice(0, 10), this.language.locale());
  }

  /** Opens a result page (zero-based) through the URL; the first page keeps a clean URL without `page`. */
  goToPage(page: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: page > 0 ? page : null },
    });
  }

  /** Deletes a trip after confirmation, then reloads the list. */
  deleteTrip(trip: TripSummary): void {
    this.dialog.open(ConfirmDialogue, {
      data: {
        prompt: this.transloco.translate('tripsPage.deleteConfirm', { title: trip.title }),
        confirm: this.transloco.translate('tripsPage.delete'),
        cancel: this.transloco.translate('tripsPage.cancel'),
      },
    }).closed.subscribe((confirmed) => {
      if (confirmed !== true) {
        return;
      }

      this.api.delete(trip.id).subscribe({
        next: () => {
          this.notifications.success(this.transloco.translate('tripsPage.deleted'));
          this.retry();
        },
        error: () => this.notifications.error(this.transloco.translate('tripsPage.deleteError')),
      });
    });
  }
}
