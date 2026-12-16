/**
 * Unit tests for the Trip Form page (`/trips/new` and `/trips/:tripId/edit`).
 *
 * Tests validation blocking, date range checks, creating a trip (`POST`),
 * editing a trip (`GET` + `PATCH`), retry on load failure, and server errors.
 */

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { TripForm } from './trip-form';

describe('trip form', () => {
  const citiesState = signal<'loading' | 'loaded' | 'error'>('loaded');
  const reloadCities = vi.fn();
  let http: HttpTestingController;

  function render(params: Record<string, string> = {}): ReturnType<typeof TestBed.createComponent<TripForm>> {
    TestBed.configureTestingModule({
      imports: [TripForm, translocoTesting()],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CitiesService, useValue: { cities: () => [], loadState: citiesState, reload: reloadCities } },
        {
          provide: LanguageService,
          useValue: { locale: signal('en'), languages: [{ code: 'en', region: 'US' }] },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap(params)),
            snapshot: { paramMap: convertToParamMap(params) },
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(TripForm);
    fixture.detectChanges();
    return fixture;
  }

  it('blocks submission while the form is invalid', () => {
    const fixture = render();

    fixture.componentInstance.submit();
    fixture.detectChanges();

    http.expectNone((r) => r.urlWithParams.startsWith('/api/v1/trips'));
    expect(fixture.componentInstance.submitted()).toBe(true);
  });

  it('rejects an end date before the start date', () => {
    const fixture = render();
    fixture.componentInstance.form.setValue({
      title: 'Rabat weekend',
      cityId: 'city-1',
      startDate: '2030-06-19',
      endDate: '2030-06-14',
    });

    fixture.componentInstance.submit();

    http.expectNone((r) => r.urlWithParams.startsWith('/api/v1/trips'));
    expect(fixture.componentInstance.rangeError()).toBe('tripsPage.form.endBeforeStart');
  });

  describe('date rules', () => {
    // Noon: the date is the same whichever offset the installed time zone data gives Morocco.
    beforeEach(() => vi.useFakeTimers({ toFake: ['Date'], now: new Date('2030-06-10T12:00:00Z') }));
    afterEach(() => vi.useRealTimers());

    const fill = (startDate: string, endDate: string) => ({ title: 'Rabat', cityId: 'city-1', startDate, endDate });

    it.each([
      ['a start date in the past', '2030-06-09', '2030-06-12', '#trip-start-past-error'],
      ['an end date more than 7 days after the start', '2030-06-10', '2030-06-18', '#trip-range-error'],
    ])('rejects %s', (_, startDate, endDate, message) => {
      const fixture = render();
      fixture.componentInstance.form.setValue(fill(startDate, endDate));

      fixture.componentInstance.submit();
      fixture.detectChanges();

      http.expectNone('/api/v1/trips');
      expect(fixture.nativeElement.querySelector(message)).not.toBeNull();
    });

    it('proposes a trip from the day it is created to 7 days later', () => {
      const fixture = render();
      const { title, cityId } = fixture.componentInstance.form.controls;
      expect(fixture.nativeElement.querySelector('#trip-start').min).toBe('2030-06-10');
      expect(fixture.nativeElement.querySelector('#trip-end').max).toBe('2030-06-17');
      title.setValue('Rabat');
      cityId.setValue('city-1');

      fixture.componentInstance.submit();

      expect(http.expectOne('/api/v1/trips').request.body).toEqual(fill('2030-06-10', '2030-06-17'));
    });

    it('moves the end date with the start date only when it no longer fits', () => {
      const { startDate, endDate } = render().componentInstance.form.controls;

      startDate.setValue('2030-06-12');
      expect(endDate.value).toBe('2030-06-17');

      startDate.setValue('2030-07-01');
      expect(endDate.value).toBe('2030-07-08');
    });

    it('still lets the visitor rename a trip that started before today and is longer than 7 days', () => {
      const fixture = render({ tripId: 'trip-1' });
      http.expectOne('/api/v1/trips/trip-1').flush({ id: 'trip-1', ...fill('2030-06-01', '2030-06-20') });
      fixture.componentInstance.form.controls.title.setValue('Renamed');

      fixture.componentInstance.submit();

      expect(http.expectOne('/api/v1/trips/trip-1').request.method).toBe('PATCH');
    });
  });

  it('posts the trip payload and opens the new itinerary', () => {
    const fixture = render();
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    fixture.componentInstance.form.setValue({
      title: 'Rabat weekend',
      cityId: 'city-1',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
    });
    fixture.componentInstance.submit();

    const request = http.expectOne('/api/v1/trips');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      title: 'Rabat weekend',
      cityId: 'city-1',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
    });
    request.flush({
      id: 'trip-1',
      title: 'Rabat weekend',
      cityId: 'city-1',
      cityName: 'Rabat',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
      days: [],
      updatedAt: '2030-06-01T10:00:00Z',
    });

    expect(navigate).toHaveBeenCalledWith(['/trips/trip-1']);
    http.verify();
  });

  it('locks the city when editing, because a trip cannot move to another city', () => {
    const fixture = render({ tripId: 'trip-1' });
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const trip = {
      id: 'trip-1',
      title: 'Rabat weekend',
      cityId: 'city-1',
      cityName: 'Rabat',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
      days: [],
      updatedAt: '2030-06-01T10:00:00Z',
    };
    http.expectOne('/api/v1/trips/trip-1').flush(trip);
    fixture.detectChanges();

    const city = fixture.nativeElement.querySelector('#trip-city') as HTMLSelectElement;
    expect(city.disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('#trip-city-locked')).not.toBeNull();

    fixture.componentInstance.form.controls.title.setValue('Rabat week');
    fixture.componentInstance.submit();

    const request = http.expectOne('/api/v1/trips/trip-1');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({
      title: 'Rabat week',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
    });
    request.flush(trip);
    http.verify();
  });

  it('explains that the cities could not load and offers a retry', () => {
    citiesState.set('error');
    const fixture = render();

    const message = fixture.nativeElement.querySelector('app-error-message') as HTMLElement;
    expect(message.textContent).toContain('Could not load host cities');
    message.querySelector('button')!.click();

    expect(reloadCities).toHaveBeenCalled();
    citiesState.set('loaded');
  });

  it('loads the existing trip in edit mode, retries on load error, and patches updates', async () => {
    const fixture = render({ tripId: 'trip-1' });
    const page = fixture.componentInstance;
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    expect(page.isEdit()).toBe(true);
    http.expectOne('/api/v1/trips/trip-1').flush({}, { status: 500, statusText: 'Error' });
    expect(page.loadError()).toBe(true);

    page.retryLoad();
    http.expectOne('/api/v1/trips/trip-1').flush({
      id: 'trip-1',
      title: 'Rabat weekend',
      cityId: 'city-1',
      cityName: 'Rabat',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
      days: [],
      updatedAt: '2030-06-01T10:00:00Z',
    });
    expect(page.form.getRawValue().title).toBe('Rabat weekend');

    page.form.controls.title.setValue('Rabat extended');
    page.submit();

    const patchReq = http.expectOne('/api/v1/trips/trip-1');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body.title).toBe('Rabat extended');
    patchReq.flush({
      id: 'trip-1',
      title: 'Rabat extended',
      cityId: 'city-1',
      cityName: 'Rabat',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
      days: [],
      updatedAt: '2030-06-02T10:00:00Z',
    });

    expect(navigateSpy).toHaveBeenCalledWith(['/trips/trip-1']);
    http.verify();
  });

  it('sets serverError when saving fails', () => {
    const fixture = render();
    const page = fixture.componentInstance;
    page.form.setValue({
      title: 'Rabat weekend',
      cityId: 'city-1',
      startDate: '2030-06-14',
      endDate: '2030-06-19',
    });

    page.submit();
    http.expectOne('/api/v1/trips').flush({}, { status: 400, statusText: 'Bad Request' });
    http.verify();

    expect(page.busy()).toBe(false);
    expect(page.serverError()).toBe(true);
  });
});
