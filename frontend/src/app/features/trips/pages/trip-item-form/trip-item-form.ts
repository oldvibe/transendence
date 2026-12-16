/**
 * Add Trip Item page component (`/trips/:tripId/items/new`).
 *
 * Lets the user add either:
 * - A personal `NOTE` (free-text note on a chosen date/time), or
 * - A catalog item (`MATCH`, `HOTEL`, `RESTAURANT`, or `PLACE`) fetched from
 *   the trip's host city.
 */

import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { LanguageService } from '@/core/services/language.service';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { CatalogChoice, ITEM_TYPES, ItemType, TripDetail } from '../../models/trip.model';
import { formatTripRange } from '../../trip-dates';
import { TripsApi } from '../../trips-api.service';

@Component({
  selector: 'app-trip-item-form',
  imports: [ErrorMessage, ReactiveFormsModule, RouterLink, TranslocoDirective],
  templateUrl: './trip-item-form.html',
})
export class TripItemForm {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);

  /** Converts route parameters into a reactive Signal so we can read `:tripId`. */
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  /** Fallback link to `/trips` if the trip ID is missing. */
  readonly tripsUrl = APP_ROUTES.trips;

  /** List of item types displayed in the Category dropdown. */
  readonly itemTypes = ITEM_TYPES;

  /** Trip ID from the URL route. */
  readonly tripId = computed(() => this.routeParams().get('tripId'));

  // --- Screen & catalog state signals ---
  /** Loaded parent trip (provides the host `cityId` and valid `startDate`/`endDate` range). */
  readonly trip = signal<TripDetail | null>(null);
  /** True while loading the parent trip. */
  readonly loading = signal(true);
  /** True if loading the parent trip failed. */
  readonly loadError = signal(false);
  /** True while submitting the new item to the API. */
  readonly busy = signal(false);
  /** True after the user clicks Submit (used to display validation messages). */
  readonly submitted = signal(false);
  /** True if saving the item or loading catalog choices failed on the server. */
  readonly serverError = signal(false);
  /** Current page of catalog choices (matches/hotels/restaurants/places) for the dropdown. */
  readonly choices = signal<CatalogChoice[]>([]);
  /** True while loading the next/previous page of catalog choices. */
  readonly choicesLoading = signal(false);
  /** Zero-based page index of the currently shown catalog choices. */
  readonly choicePage = signal(0);
  /** Total pages available for the selected catalog type in this city. */
  readonly choiceTotalPages = signal(0);

  /** Reactive form storing the item's type, optional catalog reference ID, date, time, and note. */
  readonly form = new FormGroup({
    type: new FormControl<ItemType>('NOTE', { nonNullable: true, validators: [Validators.required] }),
    refId: new FormControl('', { nonNullable: true }),
    date: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    time: new FormControl('', { nonNullable: true }),
    note: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(4000)] }),
  });

  /** Runs when the component opens: fetches the parent trip so we know its city and date bounds. */
  constructor() {
    this.loadTrip();
  }

  /** Reloads the parent trip after a loading error. */
  retryLoad = () => {
    this.loadTrip();
  };

  /** Returns true when the selected item type is a personal `NOTE` (no catalog picker needed). */
  isNote(): boolean {
    return this.form.controls.type.value === 'NOTE';
  }

  /** Returns the formatted date range of the trip (shown under the page title), or empty until loaded. */
  tripRange(): string {
    const currentTrip = this.trip();
    if (!currentTrip) {
      return '';
    }
    return formatTripRange(currentTrip.startDate, currentTrip.endDate, this.language.locale());
  }

  /** Link back to the trip itinerary page, or to `/trips` if `:tripId` is missing. */
  detailUrl(): string {
    const tripId = this.tripId();
    if (!tripId) {
      return this.tripsUrl;
    }
    return APP_ROUTES.tripDetail(tripId);
  }

  /**
   * Formats one dropdown option label.
   * Hotels, restaurants, and places have `.name`; matches have `homeTeam` vs `awayTeam`.
   */
  choiceName(choice: CatalogChoice): string {
    if (choice.name) {
      return choice.name;
    }
    const home = choice.homeTeam?.name ?? '?';
    const away = choice.awayTeam?.name ?? '?';
    return `${home} — ${away}`;
  }

  /** Called when the user selects a new item type: clears any previous choice and loads page 0. */
  onTypeChange(event: Event): void {
    const target = event.target;
    if (!(target instanceof HTMLSelectElement)) {
      return;
    }

    const type = target.value as ItemType;
    this.form.controls.type.setValue(type);
    this.form.controls.refId.setValue('');
    this.choices.set([]);
    this.choicePage.set(0);
    this.loadChoices(0);
  }

  /** Loads one page of catalog choices for the trip's city; clears choices when `NOTE` is selected. */
  loadChoices(page = 0): void {
    const currentTrip = this.trip();
    const type = this.form.controls.type.value;
    if (!currentTrip || type === 'NOTE') {
      this.choices.set([]);
      this.choicePage.set(0);
      this.choiceTotalPages.set(0);
      return;
    }

    this.choicesLoading.set(true);
    this.api.choices(type, currentTrip.cityId, page).subscribe({
      next: (result) => {
        this.choices.set(result.content);
        this.choicePage.set(result.page);
        this.choiceTotalPages.set(result.totalPages);
        this.choicesLoading.set(false);
      },
      error: () => {
        this.choices.set([]);
        this.choicesLoading.set(false);
        this.serverError.set(true);
      },
    });
  }

  /** Returns true when the entered date falls outside the trip's `startDate`..`endDate` range. */
  dateOutOfRange(): boolean {
    const currentTrip = this.trip();
    const date = this.form.controls.date.value;
    if (!currentTrip || !date) {
      return false;
    }
    return date < currentTrip.startDate || date > currentTrip.endDate;
  }

  /** Returns true when the user tried to submit a `NOTE` item without entering any text. */
  noteRequired(): boolean {
    if (!this.isNote() || !this.submitted()) {
      return false;
    }
    return !this.form.controls.note.value.trim();
  }

  /** Returns true when the user tried to submit a non-note item without choosing an option from the catalog. */
  choiceRequired(): boolean {
    if (this.isNote() || !this.submitted()) {
      return false;
    }
    return !this.form.controls.refId.value;
  }

  /** Validates all rules, posts the new item to the backend, and returns to the trip itinerary. */
  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    const currentTrip = this.trip();
    const hasValidationError =
      this.form.invalid || this.dateOutOfRange() || this.noteRequired() || this.choiceRequired();
    if (!currentTrip || hasValidationError) {
      return;
    }

    const { type, refId, date, time, note } = this.form.getRawValue();
    this.busy.set(true);

    this.api
      .addItem(currentTrip.id, {
        type,
        date,
        time: time || null,
        note: note.trim() || null,
        refId: type === 'NOTE' ? null : refId,
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          void this.router.navigate([APP_ROUTES.tripDetail(currentTrip.id)]);
        },
        error: () => {
          this.busy.set(false);
          this.serverError.set(true);
        },
      });
  }

  /** Fetches the parent trip and sets the default item date to the trip's first day. */
  private loadTrip(): void {
    const tripId = this.tripId();
    if (!tripId) {
      this.loading.set(false);
      this.loadError.set(true);
      return;
    }

    this.loading.set(true);
    this.loadError.set(false);
    this.api.get(tripId).subscribe({
      next: (trip) => {
        this.trip.set(trip);
        this.form.controls.date.setValue(trip.startDate);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.loadError.set(true);
      },
    });
  }
}
