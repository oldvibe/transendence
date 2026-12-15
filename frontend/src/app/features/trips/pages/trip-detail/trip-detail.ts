/**
 * Trip Detail (itinerary) page component (`/trips/:tripId`).
 *
 * Shows a single trip organized day by day. Users can:
 * - Reorder items up/down within a day
 * - Inline-edit an item's date, time, or note
 * - Remove items or add new ones
 * - Edit or delete the trip itself
 */

import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Dialog } from '@angular/cdk/dialog';
import { catchError, map, of, shareReplay, startWith, switchMap } from 'rxjs';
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

/** Union type describing every possible screen state for the trip detail page. */
type DetailState =
  | { status: 'loading' }
  | { status: 'success'; trip: Trip }
  | { status: 'notFound' }
  | { status: 'error' };

/** Maps each item category to a Google Material Symbols icon name. */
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
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  private readonly dialog = inject(Dialog);
  private readonly notifications = inject(NotificationService);

  /** Incremented after edits/deletions/retries to re-fetch the latest itinerary from the server. */
  private readonly retryCount = signal(0);

  /** Converts route parameters (like `:tripId`) into a reactive Signal. */
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  /** Link back to the main trips list. */
  readonly tripsUrl = APP_ROUTES.trips;

  /**
   * Inputs that cause the trip to reload when changed:
   * URL `:tripId`, active language, or the manual `retryCount`.
   */
  private readonly request = computed(() => ({
    tripId: this.routeParams().get('tripId'),
    locale: this.language.locale(),
    retry: this.retryCount(),
  }));

  /**
   * Fetches the trip whenever `request()` changes and turns the result into a Signal.
   * `shareReplay` ensures multiple template readers share the same single HTTP result.
   */
  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ tripId }) => {
        if (!tripId) {
          return of<DetailState>({ status: 'notFound' });
        }

        return this.api.get(tripId).pipe(
          map((trip): DetailState => ({ status: 'success', trip })),
          startWith<DetailState>({ status: 'loading' }),
          catchError((error: unknown) => {
            const isNotFound = error instanceof HttpErrorResponse && error.status === 404;
            return of<DetailState>({ status: isNotFound ? 'notFound' : 'error' });
          }),
        );
      }),
      shareReplay({ bufferSize: 1, refCount: true }),
    ),
    { initialValue: { status: 'loading' } as DetailState },
  );

  /** Convenience signal returning the loaded `TripDetail`, or `null` when not loaded yet. */
  readonly trip = computed(() => {
    const currentState = this.state();
    if (currentState.status !== 'success') {
      return null;
    }
    return currentState.trip;
  });

  /** Total number of planned items across every day of the trip. */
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

  /** Builds the link to edit the trip's title, city, or dates. */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Builds the link to the "Add item" form for this trip. */
  addItemUrl(tripId: string): string {
    return APP_ROUTES.tripItemNew(tripId);
  }

  /** Formats the trip's start-to-end date range in the active language. */
  dateRange(trip: Trip): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Formats a single day heading (e.g. "14 Jun 2030"). */
  dayLabel(date: string): string {
    return formatTripDate(date, this.language.locale());
  }

  /** Formats an item's date and optional time (e.g. "14 Jun 2030 · 16:30"). */
  itemDate(item: TripItem): string {
    return formatTripDateAndTime(item.date, item.time, this.language.locale());
  }

  /** Looks up the Material icon name for an item's category. */
  icon(type: ItemType): string {
    return ITEM_ICONS[type];
  }

  /** Moves an item to a zero-based position within its day; moving above position 0 is ignored. */
  move(tripId: string, item: TripItem, position: number): void {
    if (position < 0) {
      return;
    }

    this.api.updateItem(tripId, item.id, { position }).subscribe({
      next: () => this.reloadTrip(),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
    });
  }

  /** Saves inline edits to an item's date, time, and note; empty time or note clears the saved value. */
  saveItem(tripId: string, item: TripItem, date: string, time: string, note: string): void {
    if (!date) {
      return;
    }

    const payload = {
      date,
      time: time || null,
      note: note || null,
    };

    this.api.updateItem(tripId, item.id, payload).subscribe({
      next: () => this.reloadTrip(),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
    });
  }

  /** Deletes one item from the trip immediately and refreshes the timeline. */
  remove(tripId: string, item: TripItem): void {
    this.api.deleteItem(tripId, item.id).subscribe({
      next: () => this.reloadTrip(),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.removeError')),
    });
  }

  /** Asks for confirmation, then deletes the whole trip and returns to `/trips`. */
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

  /** Reloads the trip after an error. */
  retry(): void {
    this.reloadTrip();
  }

  /** Triggers a fresh `GET /api/v1/trips/:id` by incrementing `retryCount`. */
  private reloadTrip(): void {
    this.retryCount.update((count) => count + 1);
  }
}
