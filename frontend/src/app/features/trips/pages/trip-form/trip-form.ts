/**
 * Create / Edit Trip form page component (`/trips/new` and `/trips/:tripId/edit`).
 *
 * Uses one shared Reactive Form (`FormGroup`) for both modes:
 * - When `:tripId` is absent -> Create mode (starts blank, sends `POST /api/v1/trips`).
 * - When `:tripId` is present -> Edit mode (loads the existing trip, sends `PATCH /api/v1/trips/:id`).
 */

import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { CitiesService } from '@/features/cities/cities.service';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TripsApi } from '../../trips-api.service';

/** Union of all form field names so helper methods stay type-safe. */
type TripFieldName = 'title' | 'cityId' | 'startDate' | 'endDate';

@Component({
  selector: 'app-trip-form',
  imports: [ErrorMessage, ReactiveFormsModule, RouterLink, TranslocoDirective],
  templateUrl: './trip-form.html',
})
export class TripForm {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly citiesService = inject(CitiesService);

  /** Converts the route parameters Observable into a Signal so we can read `:tripId`. */
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  /** Link back to `/trips`. */
  readonly tripsUrl = APP_ROUTES.trips;

  /** Trip ID from the URL when editing, or `null` when creating a new trip. */
  readonly tripId = computed(() => this.routeParams().get('tripId'));

  /** True when the form is editing an existing trip instead of creating a new one. */
  readonly isEdit = computed(() => this.tripId() !== null);

  /** List of host cities loaded by `CitiesService` for the City dropdown. */
  readonly cities = computed(() => this.citiesService.cities());

  /** True if loading the host cities list failed. */
  readonly citiesFailed = computed(() => this.citiesService.loadState() === 'error');

  /** Retries loading the host cities dropdown. */
  readonly retryCities = () => this.citiesService.reload();

  /**
   * Reactive form holding the 4 trip fields and their client-side validation rules.
   * `nonNullable: true` guarantees each `.value` is always a `string` (never `null`).
   */
  readonly form = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    cityId: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  // --- Screen state signals ---
  /** True while fetching the existing trip in edit mode. */
  readonly loading = signal(this.tripId() !== null);
  /** True if fetching the existing trip in edit mode failed. */
  readonly loadError = signal(false);
  /** True while submitting the form to the backend (disables the Submit button). */
  readonly busy = signal(false);
  /** True once the user has clicked Submit at least once (reveals validation errors). */
  readonly submitted = signal(false);
  /** True if the backend returned an error on save. */
  readonly serverError = signal(false);

  /** Runs when the component is created: in edit mode, locks the city and loads the saved trip. */
  constructor() {
    if (this.isEdit()) {
      this.form.controls.cityId.disable();
    }
    this.loadTrip();
  }

  /** Reloads the trip in edit mode after a fetch error. */
  retryLoad = () => {
    this.loadTrip();
  };

  /** Returns true when both dates are filled in and the end date is earlier than the start date. */
  rangeInvalid(): boolean {
    const { startDate, endDate } = this.form.getRawValue();
    return Boolean(startDate && endDate && endDate < startDate);
  }

  /**
   * Decides whether to show an inline error under a field.
   * Errors stay hidden until the user touches the field or submits the form.
   */
  showError(name: TripFieldName): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || this.submitted());
  }

  /** Returns the ID of the active error message for the End Date input (for screen-reader `aria-describedby`). */
  endDateDescribedBy(): string | null {
    if (this.showError('endDate')) {
      return 'trip-end-error';
    }
    if (this.rangeInvalid()) {
      return 'trip-range-error';
    }
    return null;
  }

  /** Validates the form, sends `POST` (create) or `PATCH` (edit), and navigates to the trip's page. */
  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    if (this.form.invalid || this.rangeInvalid()) {
      this.form.markAllAsTouched();
      return;
    }

    const { cityId, ...details } = this.form.getRawValue();
    const tripId = this.tripId();
    this.busy.set(true);

    const request = tripId ? this.api.update(tripId, details) : this.api.create({ ...details, cityId });
    request.subscribe({
      next: (trip) => {
        this.busy.set(false);
        void this.router.navigate([APP_ROUTES.tripDetail(trip.id)]);
      },
      error: () => {
        this.busy.set(false);
        this.serverError.set(true);
      },
    });
  }

  /** Loads an existing trip into the form when in edit mode; exits early when creating a new trip. */
  private loadTrip(): void {
    const tripId = this.tripId();
    if (!tripId) {
      this.loading.set(false);
      return;
    }

    this.loading.set(true);
    this.loadError.set(false);
    this.api.get(tripId).subscribe({
      next: (trip) => {
        this.form.patchValue({
          title: trip.title,
          cityId: trip.cityId,
          startDate: trip.startDate,
          endDate: trip.endDate,
        });
        this.loading.set(false);
      },
      error: () => {
        this.loadError.set(true);
        this.loading.set(false);
      },
    });
  }
}
