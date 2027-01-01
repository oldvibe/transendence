
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_ROUTES } from '@/app-routes';
import { CitiesService } from '@/features/cities/cities.service';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { latestTripEnd, todayInMorocco } from '../../trip-dates';
import { TripsApi } from '../../trips-api.service';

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

  private readonly routeParams = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });

  readonly tripsUrl = APP_ROUTES.trips;

  readonly tripId = computed(() => this.routeParams().get('tripId'));

  readonly isEdit = computed(() => this.tripId() !== null);

  readonly cities = computed(() => this.citiesService.cities());

  readonly citiesFailed = computed(() => this.citiesService.loadState() === 'error');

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

  readonly loading = signal(this.tripId() !== null);
  readonly loadError = signal(false);
  readonly busy = signal(false);
  readonly submitted = signal(false);
  readonly serverError = signal(false);

  private readonly savedDates = signal<{ startDate: string; endDate: string } | null>(null);

  /** Runs when the component is created: in edit mode, locks the city and loads the saved trip. */
  constructor() {
    if (this.isEdit()) {
      this.form.controls.cityId.disable();
    } else {
      this.proposeDates();
    }
    this.loadTrip();
  }

  retryLoad = () => {
    this.loadTrip();
  };

  minStart(): string {
    const today = todayInMorocco();
    const saved = this.savedDates()?.startDate;
    return saved && saved < today ? saved : today;
  }

  maxEnd(): string | null {
    return latestTripEnd(this.form.controls.startDate.value);
  }

  startInPast(): boolean {
    const start = this.form.controls.startDate.value;
    return Boolean(start) && start !== this.savedDates()?.startDate && start < todayInMorocco();
  }

  rangeError(): string | null {
    const { startDate, endDate } = this.form.getRawValue();
    const saved = this.savedDates();
    if (!startDate || !endDate || (startDate === saved?.startDate && endDate === saved.endDate)) {
      return null;
    }
    if (endDate < startDate) {
      return 'tripsPage.form.endBeforeStart';
    }
    const latestEnd = this.maxEnd();
    return latestEnd && endDate > latestEnd ? 'tripsPage.form.tooLong' : null;
  }

  datesInvalid(): boolean {
    return this.startInPast() || this.rangeError() !== null;
  }

  startDateDescribedBy(): string | null {
    if (this.showError('startDate')) {
      return 'trip-start-error';
    }
    return this.startInPast() ? 'trip-start-past-error' : null;
  }

  showError(name: TripFieldName): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || this.submitted());
  }

  endDateDescribedBy(): string {
    if (this.showError('endDate')) {
      return 'trip-end-error';
    }
    return this.rangeError() ? 'trip-range-error' : 'trip-end-hint';
  }

  submit(): void {
    this.submitted.set(true);
    this.serverError.set(false);

    if (this.form.invalid || this.datesInvalid()) {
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

  private proposeDates(): void {
    const { startDate, endDate } = this.form.controls;
    startDate.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => {
      const latestEnd = this.maxEnd();
      if (latestEnd && !this.startInPast() && (!endDate.value || this.rangeError())) {
        endDate.setValue(latestEnd);
      }
    });
    startDate.setValue(todayInMorocco());
  }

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
        this.savedDates.set({ startDate: trip.startDate, endDate: trip.endDate });
        this.loading.set(false);
      },
      error: () => {
        this.loadError.set(true);
        this.loading.set(false);
      },
    });
  }
}
