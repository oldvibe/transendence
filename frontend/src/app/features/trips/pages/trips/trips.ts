/**
 * ============================================================================
 * Mini Documentation — trips.ts (My Trips List Page)
 * ============================================================================
 * Route:
 *   `/trips` (optional query param `?page=N`, 0-based)
 *
 * Purpose:
 *   Displays a paginated grid of the logged-in user's planned trips.
 *
 * What It Handles:
 *   1. Reads `?page=` from the URL and reloads trips automatically when
 *      either the page number or the active language changes.
 *   2. Shows loading skeletons, an error banner with Retry, an empty state,
 *      or the grid of trip cards + Next/Previous pagination controls.
 *   3. Lets the user open an itinerary, edit a trip, or delete a trip
 *      (with a confirmation dialog and toast notification).
 * ============================================================================
 */

import { Component, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Dialog } from '@angular/cdk/dialog';
import { Subscription } from 'rxjs';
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

/** Number of trip cards shown per page (fits nicely in a 3-column grid). */
const PAGE_SIZE = 9;

@Component({
  selector: 'app-trips',
  imports: [Badge, EmptyMessage, ErrorMessage, RouterLink, TranslocoDirective],
  templateUrl: './trips.html',
  styleUrl: './trips.scss',
})
export class Trips {
  // --- Injected Angular & app services ---
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  private readonly dialog = inject(Dialog);
  private readonly notifications = inject(NotificationService);

  /** Tracks the active HTTP subscription so we can cancel it if a new load starts. */
  private currentRequest?: Subscription;

  // --- Template constants ---
  /** Link to the "Create new trip" page (`/trips/new`). */
  readonly createUrl = APP_ROUTES.tripsNew;
  /** Dummy array of 9 items used by `@for` to render 9 loading skeleton cards. */
  readonly skeletons = Array.from({ length: PAGE_SIZE });

  // --- UI state signals ---
  /** Current 0-based page number, synced with `?page=` in the URL. */
  readonly page = signal(0);
  /** True while waiting for the API response. */
  readonly loading = signal(true);
  /** True if the last API request failed. */
  readonly error = signal(false);
  /** Paginated response from the backend (null before load or on error). */
  readonly result = signal<PageResponse<TripSummary> | null>(null);

  /**
   * Callback passed to `<app-error-message [retryFn]="retry">`.
   * Written as an arrow function so `this` stays bound to this component.
   */
  readonly retry = () => this.loadTrips(this.page());

  constructor() {
    // 1. Listen to URL query params (e.g. `/trips?page=1`) and extract a safe page number.
    //    `takeUntilDestroyed()` automatically unsubscribes when the page is closed.
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.page.set(this.parsePageParam(params.get('page')));
    });

    // 2. Automatically reload trips whenever `page()` or `language.locale()` changes.
    //    Re-fetching on language change ensures city/match names come back in the new language.
    effect(() => {
      const currentPage = this.page();
      this.language.locale(); // Register locale as a dependency of this effect.
      this.loadTrips(currentPage);
    });
  }

  /**
   * Fetches one page of trips from the backend and updates `loading`, `error`, and `result`.
   */
  loadTrips(page: number): void {
    // Cancel any previous in-flight request so old responses cannot overwrite newer ones.
    this.currentRequest?.unsubscribe();

    this.loading.set(true);
    this.error.set(false);

    this.currentRequest = this.api.list(page, PAGE_SIZE).subscribe({
      next: (response) => {
        this.result.set(response);
        this.loading.set(false);
      },
      error: () => {
        this.result.set(null);
        this.error.set(true);
        this.loading.set(false);
      },
    });
  }

  /** Builds the URL to open a trip's detail/itinerary page. */
  tripUrl(tripId: string): string {
    return APP_ROUTES.tripDetail(tripId);
  }

  /** Builds the URL to edit a trip's title, city, or dates. */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Formats the trip's start and end dates in the active locale. */
  dateRange(trip: TripSummary): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Formats a match kickoff timestamp (using its YYYY-MM-DD prefix) in the active locale. */
  kickoffDate(kickoffAt: string): string {
    return formatTripDate(kickoffAt.slice(0, 10), this.language.locale());
  }

  /**
   * Navigates to another page by updating the `?page=` query parameter.
   * For page 0, passes `null` so the URL stays clean (`/trips` instead of `/trips?page=0`).
   */
  goToPage(page: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: page > 0 ? page : null },
    });
  }

  /**
   * Asks the user to confirm before deleting a trip, then deletes it via the API.
   */
  deleteTrip(trip: TripSummary): void {
    // Open the shared confirmation dialog with translated labels.
    const dialogRef = this.dialog.open(ConfirmDialogue, {
      data: {
        prompt: this.transloco.translate('tripsPage.deleteConfirm', { title: trip.title }),
        confirm: this.transloco.translate('tripsPage.delete'),
        cancel: this.transloco.translate('tripsPage.cancel'),
      },
    });

    dialogRef.closed.subscribe((confirmed) => {
      // Only proceed if the user explicitly clicked the confirm button (`true`).
      if (confirmed !== true) {
        return;
      }

      this.api.delete(trip.id).subscribe({
        next: () => {
          this.notifications.success(this.transloco.translate('tripsPage.deleted'));
          this.loadTrips(this.page()); // Refresh the current page after deletion.
        },
        error: () => {
          this.notifications.error(this.transloco.translate('tripsPage.deleteError'));
        },
      });
    });
  }

  /**
   * Converts the `?page=` query param string into a safe non-negative integer.
   * Falls back to `0` for missing, negative, or invalid values.
   */
  private parsePageParam(value: string | null): number {
    if (!value || !/^\d+$/.test(value)) {
      return 0;
    }
    const parsed = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : 0;
  }
}
