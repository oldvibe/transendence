/**
 * Unit tests for the Trip Detail page (`/trips/:tripId`).
 *
 * Tests timeline rendering, empty state, 404/500 error handling, reordering items,
 * inline editing, removing items, and deleting the whole trip.
 */

import { Dialog } from '@angular/cdk/dialog';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { TripDetail } from './trip-detail';

describe('trip detail', () => {
  let http: HttpTestingController;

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

    http.expectOne((r) => r.url === '/api/v1/trips/trip-1').flush({ ...trip, days: [{ date: '2030-06-14', items: [] }] });
    fixture.detectChanges();
    http.verify();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('This itinerary has no items yet');
  });

  it('shows the not-found state for a 404', async () => {
    const fixture = await render();

    http
      .expectOne((r) => r.url === '/api/v1/trips/trip-1')
      .flush({}, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.state().status).toBe('notFound');
  });

  it('shows the error state for a 500 and retries on demand', async () => {
    const fixture = await render();

    http
      .expectOne((r) => r.url === '/api/v1/trips/trip-1')
      .flush({}, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(fixture.componentInstance.state().status).toBe('error');

    fixture.componentInstance.retry();
    fixture.detectChanges();
    http.expectOne((r) => r.url === '/api/v1/trips/trip-1').flush(trip);
    fixture.detectChanges();
    expect(fixture.componentInstance.state().status).toBe('success');
    http.verify();
  });

  it('moves, inline-edits, and removes trip items', async () => {
    const fixture = await render();
    http.expectOne((r) => r.url === '/api/v1/trips/trip-1').flush(trip);

    const item = trip.days[0].items[0];
    const page = fixture.componentInstance;

    // Moving to a negative index is ignored without making an HTTP call.
    page.move('trip-1', item, -1);
    http.expectNone('/api/v1/trips/trip-1/items/item-1');

    page.move('trip-1', item, 1);
    const moveReq = http.expectOne('/api/v1/trips/trip-1/items/item-1');
    expect(moveReq.request.method).toBe('PATCH');
    expect(moveReq.request.body).toEqual({ position: 1 });
    moveReq.flush({});
    fixture.detectChanges();
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    // Inline save converts empty time/note strings to null.
    page.saveItem('trip-1', item, '2030-06-15', '', '');
    const saveReq = http.expectOne('/api/v1/trips/trip-1/items/item-1');
    expect(saveReq.request.body).toEqual({ date: '2030-06-15', time: null, note: null });
    saveReq.flush({});
    fixture.detectChanges();
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    page.remove('trip-1', item);
    const removeReq = http.expectOne('/api/v1/trips/trip-1/items/item-1');
    expect(removeReq.request.method).toBe('DELETE');
    removeReq.flush(null);
    fixture.detectChanges();
    http.expectOne('/api/v1/trips/trip-1').flush({ ...trip, days: [] });
    http.verify();
  });

  it('deletes the trip after confirmation and navigates back to /trips', async () => {
    const fixture = await render();
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const dialog = TestBed.inject(Dialog);
    vi.spyOn(dialog, 'open').mockReturnValue({ closed: of(true) } as ReturnType<Dialog['open']>);

    fixture.componentInstance.deleteTrip(trip);

    const deleteReq = http.expectOne('/api/v1/trips/trip-1');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush(null);
    http.verify();

    expect(navigateSpy).toHaveBeenCalledWith(['/trips']);
  });
});
