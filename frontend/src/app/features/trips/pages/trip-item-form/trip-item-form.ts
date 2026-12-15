import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { CatalogChoice, ITEM_TYPES, ItemType, TripDetail } from '../../models/trip.model';
import { formatTripRange } from '../../trip-dates';
import { TripsApi } from '../../trips-api.service';
import { LanguageService } from '@/core/services/language.service';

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

  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  readonly tripsUrl = APP_ROUTES.trips;
  readonly itemTypes = ITEM_TYPES;
  readonly tripId = computed(() => this.routeParams().get('tripId'));
  readonly trip = signal<TripDetail | null>(null);
  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly serverError = signal(false);
  readonly choices = signal<CatalogChoice[]>([]);
  readonly choicesLoading = signal(false);
  readonly choicePage = signal(0);
  readonly choiceTotalPages = signal(0);

  readonly form = new FormGroup({
    type: new FormControl<ItemType>('NOTE', { nonNullable: true, validators: [Validators.required] }),
    refId: new FormControl('', { nonNullable: true }),
    date: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    time: new FormControl('', { nonNullable: true }),
    note: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(4000)] }),
  });

  /** Loads the trip, whose city and dates limit what can be added. */
  constructor() {
    this.loadTrip();
  }

  /** True for a free-text note, which needs no catalog item. */
  isNote(): boolean {
    return this.form.controls.type.value === 'NOTE';
  }

  /** Localized trip dates, shown as a hint; empty until the trip is loaded. */
  tripRange(): string {
    const trip = this.trip();
    return trip ? formatTripRange(trip.startDate, trip.endDate, this.language.locale()) : '';
  }

  /** Link back to the trip, or to the trip list when the URL has no trip id. */
  detailUrl(): string {
    const tripId = this.tripId();
    return tripId ? APP_ROUTES.tripDetail(tripId) : this.tripsUrl;
  }

  /** Display name of a choice; matches have no name, so their teams are shown. */
  choiceName(choice: CatalogChoice): string {
    return choice.name ?? `${choice.homeTeam?.name ?? '?'} — ${choice.awayTeam?.name ?? '?'}`;
  }

  /** Switches the item type, clearing the previous selection and loading matching choices. */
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

  /** Loads one page of the trip city's items of the selected type; notes have none. */
  loadChoices(page = 0): void {
    const trip = this.trip();
    const type = this.form.controls.type.value;
    if (!trip || type === 'NOTE') {
      this.choices.set([]);
      this.choicePage.set(0);
      this.choiceTotalPages.set(0);
      return;
    }

    this.choicesLoading.set(true);
    this.api.choices(type, trip.cityId, page).subscribe({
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

  /** True when the chosen date is outside the trip. */
  dateOutOfRange(): boolean {
    const trip = this.trip();
    const date = this.form.controls.date.value;
    return Boolean(trip && date && (date < trip.startDate || date > trip.endDate));
  }

  /** True when submitting a note without text. */
  noteRequired(): boolean {
    return this.isNote() && this.submitted() && !this.form.controls.note.value.trim();
  }

  /** True when submitting a catalog item without choosing one. */
  choiceRequired(): boolean {
    return !this.isNote() && this.submitted() && !this.form.controls.refId.value;
  }

  /** Adds the item when the form is valid, then returns to the trip page. */
  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    const trip = this.trip();
    if (!trip || this.form.invalid || this.dateOutOfRange() || this.noteRequired() || this.choiceRequired()) {
      return;
    }

    const { type, refId, date, time, note } = this.form.getRawValue();
    this.busy.set(true);

    this.api.addItem(trip.id, {
      type,
      date,
      time: time || null,
      note: note.trim() || null,
      refId: type === 'NOTE' ? null : refId,
    }).subscribe({
      next: () => {
        this.busy.set(false);
        void this.router.navigate([APP_ROUTES.tripDetail(trip.id)]);
      },
      error: () => {
        this.busy.set(false);
        this.serverError.set(true);
      },
    });
  }

  /** Loads the trip and preselects its first day. */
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

  /** Loads the trip again after an error. */
  retryLoad = () => this.loadTrip();
}
