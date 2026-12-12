/**
 * ============================================================================
 * Mini Documentation — trip-form.spec.ts
 * ============================================================================
 * Purpose:
 *   Unit tests for the `TripForm` component (create mode).
 *
 * What Is Tested:
 *   1. Blocks submission when required fields are empty.
 *   2. Rejects submission when `endDate` is before `startDate` (`rangeInvalid()`).
 *   3. Sends `POST /api/v1/trips` with form data and navigates to `/trips/:id`.
 * ============================================================================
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
  let http: HttpTestingController;

  /**
   * Helper to mount `TripForm` in create mode (no `tripId` param).
   */
  function render(): ReturnType<typeof TestBed.createComponent<TripForm>> {
    TestBed.configureTestingModule({
      imports: [TripForm, translocoTesting()],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CitiesService, useValue: { cities: () => [] } },
        {
          provide: LanguageService,
          useValue: { locale: signal('en'), languages: [{ code: 'en', region: 'US' }] },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({})),
            snapshot: { paramMap: convertToParamMap({}) },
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

    // Submit without filling any fields -> no HTTP request should be sent.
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
    expect(fixture.componentInstance.rangeInvalid()).toBe(true);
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

    // Expect a POST with the exact form payload.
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

    // After saving, user should be redirected to the new trip's detail page.
    expect(navigate).toHaveBeenCalledWith(['/trips/trip-1']);
    http.verify();
  });
});
