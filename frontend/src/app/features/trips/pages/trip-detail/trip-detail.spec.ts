/**
 * ============================================================================
 * Mini Documentation — trip-detail.spec.ts
 * ============================================================================
 * Purpose:
 *   Unit tests for the `TripDetail` page component.
 *
 * What Is Tested:
 *   1. Renders trip details, day timeline items, and computed `itemCount()`.
 *   2. Renders the empty itinerary message when all days have 0 items.
 *   3. Switches to `'notFound'` state when the backend returns HTTP 404.
 * ============================================================================
 */

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { TripDetail } from './trip-detail';

describe('trip detail', () => {
  let http: HttpTestingController;

  /**
   * Helper to mount `TripDetail` with route parameter `tripId = 'trip-1'`.
   */
  async function render(): Promise<ComponentFixture<TripDetail>> {
    TestBed.configureTestingModule({
      imports: [TripDetail, translocoTesting()],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: LanguageService,
          useValue: { locale: signal('en'), languages: [{ code: 'en', region: 'US' }] },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({ tripId: 'trip-1' })),
            snapshot: { paramMap: convertToParamMap({ tripId: 'trip-1' }) },
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(TripDetail);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  /** Sample trip fixture returned by mock HTTP responses. */
  const trip = {
    id: 'trip-1',
    title: 'Rabat weekend',
    cityId: 'city-1',
    cityName: 'Rabat',
    startDate: '2030-06-14',
    endDate: '2030-06-19',
    updatedAt: '2030-06-01T10:00:00Z',
    days: [{
      date: '2030-06-14',
      items: [{
        id: 'item-1',
        type: 'PLACE' as const,
        refId: 'place-1',
        title: 'Kasbah of the Udayas',
        subtitle: 'Rue Bazo, Rabat',
        imageUrl: null,
        placeType: 'ATTRACTION',
        date: '2030-06-14',
        time: '16:30',
        position: 0,
        note: 'Sunset coastal walk',
      }],
    }],
  };

  it('renders the day timeline with item labels', async () => {
    const fixture = await render();

    http.expectOne((r) => r.url === '/api/v1/trips/trip-1').flush(trip);
    fixture.detectChanges();
    http.verify();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Rabat weekend');
    expect(text).toContain('Kasbah of the Udayas');
    expect(text).toContain('Sunset coastal walk');
    expect(fixture.componentInstance.itemCount()).toBe(1);
  });

  it('renders the empty itinerary state when no items are stored', async () => {
    const fixture = await render();

    // Flush a trip whose days contain no items.
    http.expectOne((r) => r.url === '/api/v1/trips/trip-1').flush({ ...trip, days: [{ date: '2030-06-14', items: [] }] });
    fixture.detectChanges();
    http.verify();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('This itinerary has no items yet');
  });

  it('shows the not-found state for a 404', async () => {
    const fixture = await render();

    // Simulate a 404 response from the backend.
    http
      .expectOne((r) => r.url === '/api/v1/trips/trip-1')
      .flush({}, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.state().status).toBe('notFound');
  });
});
