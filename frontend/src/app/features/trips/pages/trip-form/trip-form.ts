/**
 * ============================================================================
 * Mini Documentation — trip-form.ts (Create / Edit Trip Page)
 * ============================================================================
 * Routes:
 *   - `/trips/new`           -> Create mode (no `:tripId` route param)
 *   - `/trips/:tripId/edit`  -> Edit mode (`:tripId` route param present)
 *
 * Purpose:
 *   Shared Reactive Form page used both to create a new trip and to edit
 *   an existing trip's title, destination city, start date, and end date.
 *
 * Flow:
 *   1. If `:tripId` exists, fetch the trip and pre-fill the form inputs.
 *   2. Validate required fields + ensure `endDate >= startDate`.
 *   3. Send `POST /api/v1/trips` (create) or `PATCH /api/v1/trips/:tripId` (edit),
 *      then redirect to `/trips/:tripId`.
 * ============================================================================
 */

import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { CitiesService } from '@/features/cities/cities.service';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TripPayload } from '../../models/trip.model';
import { TripsApi } from '../../trips-api.service';

@Component({
  selector: 'app-trip-form',
  imports: [ErrorMessage, ReactiveFormsModule, RouterLink, TranslocoDirective],
  templateUrl: './trip-form.html',
})
export class TripForm {
  // --- Injected Angular & app services ---
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(TripsApi);
  private readonly citiesService = inject(CitiesService);

  /** Reactive view of the URL route parameters (used to read `:tripId`). */
  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  /** Link back to `/trips`. */
  readonly tripsUrl = APP_ROUTES.trips;
  /** Trip ID from the URL, or `null` when creating a new trip. */
  readonly tripId = computed(() => this.routeParams().get('tripId'));
  /** `true` on `/trips/:tripId/edit`, `false` on `/trips/new`. */
  readonly isEdit = computed(() => this.tripId() !== null);
  /** List of host cities shown in the city dropdown. */
  readonly cities = computed(() => this.citiesService.cities());

  /**
   * Reactive form holding the 4 trip fields.
   * `nonNullable: true` guarantees `.value` / `.getRawValue()` return `string` instead of `string | null`.
   */
  readonly form = new FormGroup({
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(120)] }),
    cityId: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  // --- UI state signals ---
  /** True while fetching the existing trip in edit mode. */
  readonly loading = signal(this.tripId() !== null);
  /** True if loading the existing trip failed. */
  readonly loadError = signal(false);
  /** True while submitting the create/update request (disables the Submit button). */
  readonly busy = signal(false);
  /** True after the user clicks Submit at least once (used to reveal validation errors). */
  readonly submitted = signal(false);
  /** True if the backend rejected the save request. */
  readonly serverError = signal(false);

  /** Retry callback for `<app-error-message [retryFn]="retryLoad">`. */
  readonly retryLoad = () => this.loadTrip();

  constructor() {
    this.loadTrip();
  }

  /**
   * Loads the existing trip when in edit mode and fills the form.
   * In create mode (`tripId === null`), simply turns off the loading state.
   */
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
        // Pre-fill all form controls with the loaded trip values.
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

  /**
   * Returns `true` if both dates are entered and `endDate` is earlier than `startDate`.
   * ISO YYYY-MM-DD strings compare chronologically with standard `<` / `>`.
   */
  rangeInvalid(): boolean {
    const { startDate, endDate } = this.form.getRawValue();
    return Boolean(startDate && endDate && endDate < startDate);
  }

  /**
   * Determines whether to display the validation error message under a field.
   * Shows errors only after the field was touched or after a submit attempt.
   */
  showError(name: 'title' | 'cityId' | 'startDate' | 'endDate'): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || this.submitted());
  }

  /**
   * Validates the form and either creates a new trip or updates the existing one.
   */
  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    // Stop if any required field is invalid or the end date is before the start date.
    if (this.form.invalid || this.rangeInvalid()) {
      this.form.markAllAsTouched();
      return;
    }

    const payload: TripPayload = this.form.getRawValue();
    const tripId = this.tripId();
    this.busy.set(true);

    // Choose PATCH (update) if we have a tripId, otherwise POST (create).
    const request = tripId ? this.api.update(tripId, payload) : this.api.create(payload);

    request.subscribe({
      next: (savedTrip) => {
        this.busy.set(false);
        // Open the trip's itinerary page after saving.
        void this.router.navigate([APP_ROUTES.tripDetail(savedTrip.id)]);
      },
      error: () => {
        this.busy.set(false);
        this.serverError.set(true);
      },
    });
  }
}
