/**
 * ============================================================================
 * Mini Documentation — trip-detail.ts (Trip Itinerary Page)
 * ============================================================================
 * Route:
 *   `/trips/:tripId`
 *
 * Purpose:
 *   Displays a single trip's header summary and its day-by-day itinerary.
 *
 * What It Handles:
 *   1. Loads the trip from `/api/v1/trips/:tripId` whenever the route param
 *      `tripId` or the user's selected language changes.
 *   2. Separates 404 responses (`'notFound'`) from other failures (`'error'`).
 *   3. Lets the user edit/delete the trip, add new items, inline-edit an
 *      item's date/time/note, reorder items up/down, or remove items.
 * ============================================================================
 */

import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Dialog } from '@angular/cdk/dialog';
import { Subscription } from 'rxjs';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { NotificationService } from '@/core/services/notification.service';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { ItemType, TripDetail as Trip, TripItem } from '../../models/trip.model';
import { formatTripDate, formatTripDateAndTime, formatTripRange } from '../../trip-dates';
import { TripsApi } from '../../trips-api.service';

/** Possible loading states for the Trip Detail page. */
type DetailStatus = 'loading' | 'success' | 'notFound' | 'error';

/** Maps each item type to a Material Symbols icon name. */
const ITEM_ICONS: Record<ItemType, string> = {
  NOTE: 'event_note',
  MATCH: 'sports_soccer',
  HOTEL: 'hotel',
  RESTAURANT: 'restaurant',
  PLACE: 'place',
};

@Component({
  selector: 'app-trip-detail',
  imports: [EmptyMessage, ErrorMessage, RouterLink, TranslocoDirective],
  templateUrl: './trip-detail.html',
})
export class TripDetail {
  // --- Injected Angular & app services ---
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  private readonly dialog = inject(Dialog);
  private readonly notifications = inject(NotificationService);

  /** Tracks the active HTTP request so we can cancel it if the route changes. */
  private currentRequest?: Subscription;

  /** Link back to the trips list (`/trips`). */
  readonly tripsUrl = APP_ROUTES.trips;

  // --- UI state signals ---
  /** Trip ID extracted from the `:tripId` URL parameter. */
  readonly tripId = signal<string | null>(null);
  /** Current page status: loading, success, notFound (404), or error. */
  readonly status = signal<DetailStatus>('loading');
  /** Loaded trip data (null when loading, missing, or failed). */
  readonly trip = signal<Trip | null>(null);

  /**
   * Convenience wrapper `{ status }` used by the template's `@switch (state().status)`
   * and unit tests.
   */
  readonly state = computed(() => ({ status: this.status() }));

  /** Total number of items across all days of the current trip. */
  readonly itemCount = computed(() => {
    const currentTrip = this.trip();
    if (!currentTrip) {
      return 0;
    }

    let total = 0;
    for (const day of currentTrip.days) {
      total += day.items.length;
    }
    return total;
  });

  /**
   * Callback passed to `<app-error-message [retryFn]="retry">`.
   * Arrow function keeps `this` bound to this component when invoked.
   */
  readonly retry = () => this.loadTrip();

  constructor() {
    // 1. Watch the `:tripId` URL parameter (automatically unsubscribes on destroy).
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.tripId.set(params.get('tripId'));
    });

    // 2. Automatically load (or reload) the trip whenever `tripId()` or `language.locale()` changes.
    effect(() => {
      this.tripId();
      this.language.locale();
      this.loadTrip();
    });
  }

  /**
   * Fetches the trip from the API and updates `status` and `trip`.
   */
  loadTrip(): void {
    // Cancel any previous request before starting a new one.
    this.currentRequest?.unsubscribe();

    const id = this.tripId();
    if (!id) {
      this.trip.set(null);
      this.status.set('notFound');
      return;
    }

    this.status.set('loading');

    this.currentRequest = this.api.get(id).subscribe({
      next: (loadedTrip) => {
        this.trip.set(loadedTrip);
        this.status.set('success');
      },
      error: (err: unknown) => {
        this.trip.set(null);
        // Show a dedicated "Not found" screen on HTTP 404; otherwise show generic error + Retry.
        if (err instanceof HttpErrorResponse && err.status === 404) {
          this.status.set('notFound');
        } else {
          this.status.set('error');
        }
      },
    });
  }

  // --- URL & formatting helpers for the template ---

  /** Returns the URL to edit this trip (`/trips/:tripId/edit`). */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Returns the URL to add a new item to this trip (`/trips/:tripId/items/new`). */
  addItemUrl(tripId: string): string {
    return APP_ROUTES.tripItemNew(tripId);
  }

  /** Formats the trip's start–end date range in the active language. */
  dateRange(trip: Trip): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Formats a day heading (e.g. "Jun 14, 2030") in the active language. */
  dayLabel(date: string): string {
    return formatTripDate(date, this.language.locale());
  }

  /** Formats an item's date and optional time (e.g. "Jun 14, 2030 · 16:30"). */
  itemDate(item: TripItem): string {
    return formatTripDateAndTime(item.date, item.time, this.language.locale());
  }

  /** Returns the Material icon name for a given item type. */
  icon(type: ItemType): string {
    return ITEM_ICONS[type];
  }

  // --- Itinerary item & trip actions ---

  /**
   * Moves an item up or down within its day by sending its new `position` to the backend,
   * then reloads the trip so the reordered list is displayed.
   */
  move(tripId: string, item: TripItem, position: number): void {
    if (position < 0) {
      return;
    }

    this.api.updateItem(tripId, item.id, { position }).subscribe({
      next: () => this.loadTrip(),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
    });
  }

  /**
   * Saves changes made inside an item's inline "Edit" `<details>` panel
   * (date, optional time, optional note) and reloads the trip.
   */
  saveItem(tripId: string, item: TripItem, date: string, time: string, note: string): void {
    // Do not send an empty date; the date input is required.
    if (!date) {
      return;
    }

    this.api
      .updateItem(tripId, item.id, {
        date,
        time: time || null,
        note: note || null,
      })
      .subscribe({
        next: () => this.loadTrip(),
        error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
      });
  }

  /**
   * Removes an item from the trip and reloads the itinerary.
   */
  remove(tripId: string, item: TripItem): void {
    this.api.deleteItem(tripId, item.id).subscribe({
      next: () => this.loadTrip(),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.removeError')),
    });
  }

  /**
   * Prompts for confirmation before deleting the whole trip,
   * then navigates back to `/trips` on success.
   */
  deleteTrip(trip: Trip): void {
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
          void this.router.navigate([this.tripsUrl]);
        },
        error: () => this.notifications.error(this.transloco.translate('tripsPage.deleteError')),
      });
    });
  }
}
