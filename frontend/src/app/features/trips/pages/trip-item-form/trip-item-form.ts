/**
 * ============================================================================
 * Mini Documentation — trip-item-form.ts (Add Item to Trip Page)
 * ============================================================================
 * Route:
 *   `/trips/:tripId/items/new`
 *
 * Purpose:
 *   Form page for adding a new item (`NOTE`, `MATCH`, `HOTEL`, `RESTAURANT`,
 *   or `PLACE`) to an existing trip.
 *
 * Flow:
 *   1. Load the parent trip so we know its `cityId` and allowed `[startDate, endDate]`.
 *   2. If the user selects `NOTE`, they only enter date, optional time, and note text.
 *   3. If the user selects `MATCH` / `HOTEL` / `RESTAURANT` / `PLACE`, we load
 *      paginated catalog choices filtered by the trip's `cityId`.
 *   4. Validate date range + required note/choice, submit `POST /api/v1/trips/:id/items`,
 *      and redirect back to `/trips/:id`.
 * ============================================================================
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
  // --- Injected Angular & app services ---
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly language = inject(LanguageService);

  /** Reactive view of route params to extract `:tripId`. */
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  // --- Constants & route signals ---
  readonly tripsUrl = APP_ROUTES.trips;
  readonly itemTypes = ITEM_TYPES;
  readonly tripId = computed(() => this.routeParams().get('tripId'));

  // --- Parent trip loading signals ---
  readonly trip = signal<TripDetail | null>(null);
  readonly loading = signal(true);
  readonly loadError = signal(false);

  // --- Form submission signals ---
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly serverError = signal(false);

  // --- Catalog choices dropdown state (used when type !== 'NOTE') ---
  readonly choices = signal<CatalogChoice[]>([]);
  readonly choicesLoading = signal(false);
  readonly choicePage = signal(0);
  readonly choiceTotalPages = signal(0);

  /**
   * Reactive form for the new trip item.
   * Default type is `'NOTE'`, and `date` is initialized to `trip.startDate` once loaded.
   */
  readonly form = new FormGroup({
    type: new FormControl<ItemType>('NOTE', { nonNullable: true, validators: [Validators.required] }),
    refId: new FormControl('', { nonNullable: true }),
    date: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    time: new FormControl('', { nonNullable: true }),
    note: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(4000)] }),
  });

  /** Retry callback for `<app-error-message [retryFn]="retryLoad">`. */
  readonly retryLoad = () => this.loadTrip();

  constructor() {
    this.loadTrip();
  }

  /** True when the user is adding a free-text note instead of a catalog item. */
  isNote(): boolean {
    return this.form.controls.type.value === 'NOTE';
  }

  /** Formatted date range of the parent trip for the page subtitle. */
  tripRange(): string {
    const currentTrip = this.trip();
    if (!currentTrip) {
      return '';
    }
    return formatTripRange(currentTrip.startDate, currentTrip.endDate, this.language.locale());
  }

  /** URL back to the parent trip's itinerary (`/trips/:tripId`). */
  detailUrl(): string {
    const id = this.tripId();
    return id ? APP_ROUTES.tripDetail(id) : this.tripsUrl;
  }

  /**
   * Builds a readable label for a catalog option.
   * Hotels/restaurants/places use `.name`; matches format "Home Team — Away Team".
   */
  choiceName(choice: CatalogChoice): string {
    if (choice.name) {
      return choice.name;
    }
    const home = choice.homeTeam?.name ?? '?';
    const away = choice.awayTeam?.name ?? '?';
    return `${home} — ${away}`;
  }

  /**
   * Called when the user changes the Item Type `<select>` dropdown.
   * Clears any previously chosen item (`refId`) and fetches page 0 of the new type's catalog.
   */
  onTypeChange(): void {
    this.form.controls.refId.setValue('');
    this.choices.set([]);
    this.choicePage.set(0);
    this.loadChoices(0);
  }

  /**
   * Fetches one page of catalog choices (matches, hotels, restaurants, or places)
   * belonging to the trip's city. Does nothing if the selected type is `'NOTE'`.
   */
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

  // --- Conditional validation helpers ---

  /** Returns true if the chosen date falls outside `[trip.startDate, trip.endDate]`. */
  dateOutOfRange(): boolean {
    const currentTrip = this.trip();
    const date = this.form.controls.date.value;
    if (!currentTrip || !date) {
      return false;
    }
    return date < currentTrip.startDate || date > currentTrip.endDate;
  }

  /** For `NOTE` items, non-empty note text is required after submission. */
  noteRequired(): boolean {
    return this.isNote() && this.submitted() && !this.form.controls.note.value.trim();
  }

  /** For non-`NOTE` items (match/hotel/restaurant/place), a catalog selection is required. */
  choiceRequired(): boolean {
    return !this.isNote() && this.submitted() && !this.form.controls.refId.value;
  }

  /**
   * Validates the form and posts the new item to `/api/v1/trips/:tripId/items`.
   */
  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    const currentTrip = this.trip();
    const hasValidationError =
      !currentTrip ||
      this.form.invalid ||
      this.dateOutOfRange() ||
      this.noteRequired() ||
      this.choiceRequired();

    if (hasValidationError) {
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

  /**
   * Fetches the parent trip so we know its `cityId` and valid date bounds.
   */
  private loadTrip(): void {
    const id = this.tripId();
    if (!id) {
      this.loading.set(false);
      this.loadError.set(true);
      return;
    }

    this.loading.set(true);
    this.loadError.set(false);

    this.api.get(id).subscribe({
      next: (loadedTrip) => {
        this.trip.set(loadedTrip);
        // Pre-fill the date input with the first day of the trip.
        this.form.controls.date.setValue(loadedTrip.startDate);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.loadError.set(true);
      },
    });
  }
}
