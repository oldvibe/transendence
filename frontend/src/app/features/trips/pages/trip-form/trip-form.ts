import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { CitiesService } from '@/features/cities/cities.service';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TripsApi } from '../../trips-api.service';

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

  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  readonly tripsUrl = APP_ROUTES.trips;
  readonly tripId = computed(() => this.routeParams().get('tripId'));
  readonly isEdit = computed(() => this.tripId() !== null);
  readonly cities = computed(() => this.citiesService.cities());
  readonly citiesFailed = computed(() => this.citiesService.loadState() === 'error');
  readonly retryCities = () => this.citiesService.reload();

  readonly form = new FormGroup({
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(120)] }),
    cityId: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  readonly loading = signal(this.tripId() !== null);
  readonly loadError = signal(false);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly serverError = signal(false);

  /** In edit mode, locks the city and fills the form with the saved trip. */
  constructor() {
    if (this.isEdit()) {
      this.form.controls.cityId.disable();
    }
    this.loadTrip();
  }

  /** Loads the trip again after an error. */
  retryLoad = () => this.loadTrip();

  /** Loads the trip being edited; does nothing when creating a new one. */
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

  /** True when both dates are set and the end is before the start. */
  rangeInvalid(): boolean {
    const { startDate, endDate } = this.form.getRawValue();
    return Boolean(startDate && endDate && endDate < startDate);
  }

  /** Whether to show a field error: only once the user touched the field or tried to submit. */
  showError(name: 'title' | 'cityId' | 'startDate' | 'endDate'): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || this.submitted());
  }

  /** Creates or updates the trip when the form is valid, then opens its page. */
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
}
