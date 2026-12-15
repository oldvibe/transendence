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

type DetailState =
  | { status: 'loading' }
  | { status: 'success'; trip: Trip }
  | { status: 'notFound' }
  | { status: 'error' };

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
  private readonly retryCount = signal(0);
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  readonly tripsUrl = APP_ROUTES.trips;

  private readonly request = computed(() => ({
    tripId: this.routeParams().get('tripId'),
    locale: this.language.locale(),
    retry: this.retryCount(),
  }));

  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ tripId }) => {
        if (!tripId) {
          return of<DetailState>({ status: 'notFound' as const });
        }

        return this.api.get(tripId).pipe(
          map((trip): DetailState => ({ status: 'success' as const, trip })),
          startWith<DetailState>({ status: 'loading' as const }),
          catchError((error: unknown) =>
            of<DetailState>(
              error instanceof HttpErrorResponse && error.status === 404
                ? { status: 'notFound' as const }
                : { status: 'error' as const },
            ),
          ),
        );
      }),
      shareReplay({ bufferSize: 1, refCount: true }),
    ),
    { initialValue: { status: 'loading' } as DetailState },
  );

  readonly trip = computed(() => {
    const state = this.state();
    return state.status === 'success' ? state.trip : null;
  });
  readonly itemCount = computed(() =>
    this.trip()?.days.reduce((total, day) => total + day.items.length, 0) ?? 0,
  );

  /** Link to the edit form. */
  editUrl(tripId: string): string {
    return APP_ROUTES.tripEdit(tripId);
  }

  /** Link to the form that adds an item to this trip. */
  addItemUrl(tripId: string): string {
    return APP_ROUTES.tripItemNew(tripId);
  }

  /** Localized date range of the trip. */
  dateRange(trip: Trip): string {
    return formatTripRange(trip.startDate, trip.endDate, this.language.locale());
  }

  /** Localized heading of one trip day. */
  dayLabel(date: string): string {
    return formatTripDate(date, this.language.locale());
  }

  /** Localized date of an item, with its time when set. */
  itemDate(item: TripItem): string {
    return formatTripDateAndTime(item.date, item.time, this.language.locale());
  }

  /** Material icon for an item type. */
  icon(type: ItemType): string {
    return ITEM_ICONS[type];
  }

  /** Moves an item to a zero-based position within its day; moving above the first is ignored. */
  move(tripId: string, item: TripItem, position: number): void {
    if (position < 0) {
      return;
    }

    this.api.updateItem(tripId, item.id, { position }).subscribe({
      next: () => this.retryCount.update((count) => count + 1),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
    });
  }

  /** Saves the inline edit of an item; empty time or note clears the stored value. */
  saveItem(tripId: string, item: TripItem, date: string, time: string, note: string): void {
    if (!date) {
      return;
    }

    this.api.updateItem(tripId, item.id, { date, time: time || null, note: note || null }).subscribe({
      next: () => this.retryCount.update((count) => count + 1),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.itemUpdateError')),
    });
  }

  /** Removes an item from the trip without asking for confirmation. */
  remove(tripId: string, item: TripItem): void {
    this.api.deleteItem(tripId, item.id).subscribe({
      next: () => this.retryCount.update((count) => count + 1),
      error: () => this.notifications.error(this.transloco.translate('tripsPage.removeError')),
    });
  }

  /** Deletes the trip after confirmation, then returns to the trip list. */
  deleteTrip(trip: Trip): void {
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
          void this.router.navigate([this.tripsUrl]);
        },
        error: () => this.notifications.error(this.transloco.translate('tripsPage.deleteError')),
      });
    });
  }

  /** Reloads the trip after an error. */
  retry(): void {
    this.retryCount.update((count) => count + 1);
  }
}
