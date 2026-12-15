/**
 * Trips list page component (`/trips`).
 *
 * Displays all trips created by the signed-in user in a paginated grid.
 * Reads the `?page=` URL query parameter so pagination links stay shareable
 * and work with browser Back/Forward buttons.
 */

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

/** Represents the three possible states when loading the trips list. */
type TripsState =
  | { status: 'loading' | 'error'; page: null }
  | { status: 'success'; page: PageResponse<TripSummary> };

/** Number of trip cards displayed per page. */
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

  /** Incrementing this counter triggers a fresh API fetch (used for retry and after delete). */
  private readonly retryCount = signal(0);

  /** Converts the Angular Router `queryParamMap` Observable into a Signal so we can read `?page=`. */
  private readonly queryParamMap = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  /** Route path for the "New trip" button. */
  readonly createUrl = APP_ROUTES.tripsNew;

  /** Placeholder array used to render 9 loading skeleton cards while fetching. */
  readonly skeletons = Array.from({ length: PAGE_SIZE });

  /** Zero-based page index parsed safely from `?page=` (defaults to 0 if missing or invalid). */
  readonly page = computed(() => this.parsePageParam(this.queryParamMap().get('page')));

  /**
   * Inputs that should trigger a reload whenever any of them changes:
   * page number, active language (localized city/match names), or retry counter.
   */
  private readonly request = computed(() => ({
    page: this.page(),
    locale: this.language.locale(),
    retry: this.retryCount(),
  }));

  /**
   * Automatically fetches trips whenever `request()` changes.
   * `switchMap` cancels any previous unfinished HTTP request if a new one starts.
   */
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

  /** The loaded `PageResponse` when successful, or `null` while loading/error. */
  readonly result = computed(() => this.state().page);

  /** True while the trips list is currently loading. */
  readonly loading = computed(() => this.state().status === 'loading');

  /** True if the last load failed with an error. */
  readonly error = computed(() => this.state().status === 'error');

  /** Reloads the current page after an error or after deleting a trip. */
  readonly retry = () => {
    this.retryCount.update((count) => count + 1);
  };

  /** Builds the router URL to open a trip's itinerary page. */
  tripUrl(tripId: string): string {
    return APP_ROUTES.tripDetail(tripId);
  }

  /** Builds the router URL to edit a trip's title, city, or dates. */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Formats the trip's start and end dates in the current UI language. */
  dateRange(trip: TripSummary): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Formats the kickoff date (YYYY-MM-DD part of ISO timestamp) of the trip's next match. */
  kickoffDate(kickoffAt: string): string {
    return formatTripDate(kickoffAt.slice(0, 10), this.language.locale());
  }

  /**
   * Navigates to a zero-based page by updating the `?page=` URL query param.
   * Page 0 clears `?page=` to keep the main `/trips` URL clean.
   */
  goToPage(page: number): void {
    const queryParams = { page: page > 0 ? page : null };
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
    });
  }

  /** Opens a confirmation modal and, if confirmed, deletes the trip and reloads the list. */
  deleteTrip(trip: TripSummary): void {
    const dialogRef = this.dialog.open(ConfirmDialogue, {
      data: {
        prompt: this.transloco.translate('tripsPage.deleteConfirm', { title: trip.title }),
        confirm: this.transloco.translate('tripsPage.delete'),
        cancel: this.transloco.translate('tripsPage.cancel'),
      },
    });

    dialogRef.closed.subscribe((confirmed) => {
      if (confirmed !== true) {
        return;
      }

      this.api.delete(trip.id).subscribe({
        next: () => {
          this.notifications.success(this.transloco.translate('tripsPage.deleted'));
          this.retry();
        },
        error: () => {
          this.notifications.error(this.transloco.translate('tripsPage.deleteError'));
        },
      });
    });
  }

  /** Parses a `?page=` string into a safe non-negative integer (falls back to 0). */
  private parsePageParam(value: string | null): number {
    if (!value || !/^\d+$/.test(value)) {
      return 0;
    }
    const parsed = Number(value);
    if (!Number.isSafeInteger(parsed)) {
      return 0;
    }
    return parsed;
  }
}
