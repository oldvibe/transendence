/**
 * Unit tests for the Trips list page (`/trips`).
 *
 * Tests initial loading, URL query-param pagination, card metadata rendering,
 * error handling, page navigation, and deleting a trip via confirmation dialog.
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
import { Trips } from './trips';

describe('trips list', () => {
  let http: HttpTestingController;

  async function render(queryParams: Record<string, string> = {}): Promise<ComponentFixture<Trips>> {
    TestBed.configureTestingModule({
      imports: [Trips, translocoTesting()],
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
            queryParamMap: of(convertToParamMap(queryParams)),
            snapshot: { queryParamMap: convertToParamMap(queryParams) },
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Trips);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  it('loads the first page of trips with the active language', async () => {
    const fixture = await render();

    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('9');
    expect(request.request.headers.get('Accept-Language')).toBe('en-US');

    request.flush({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.result()?.content).toEqual([]);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No trips planned yet');
  });

  it('requests the page from the URL and renders trip cards', async () => {
    const fixture = await render({ page: '1' });

    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('page')).toBe('1');
    request.flush({
      content: [{
        id: 'trip-1',
        title: 'Casablanca group stage',
        cityId: 'city-1',
        cityName: 'Casablanca',
        startDate: '2030-06-14',
        endDate: '2030-06-19',
        nextMatch: null,
        hotelName: null,
        itemCount: 3,
      }],
      page: 1,
      size: 9,
      totalElements: 10,
      totalPages: 2,
    });
    fixture.detectChanges();
    http.verify();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Casablanca group stage');
    expect(text).toContain('3 items');
  });

  it('shows the error state when the request fails', async () => {
    const fixture = await render();

    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips'))
      .flush({}, { status: 500, statusText: 'Error' });
    fixture.detectChanges();

    expect(fixture.componentInstance.error()).toBe(true);
    expect(fixture.componentInstance.loading()).toBe(false);
    http.verify();
  });

  it('renders next match and hotel info and navigates on goToPage', async () => {
    const fixture = await render();
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips')).flush({
      content: [{
        id: 'trip-2',
        title: 'Marrakech trip',
        cityId: 'city-2',
        cityName: 'Marrakech',
        startDate: '2030-06-15',
        endDate: '2030-06-15',
        nextMatch: {
          id: 'match-1',
          homeTeam: 'Morocco',
          awayTeam: 'Spain',
          kickoffAt: '2030-06-15T20:00:00Z',
          stadiumName: 'Grand Stade',
        },
        hotelName: 'Riad Atlas',
        itemCount: 1,
      }],
      page: 0,
      size: 9,
      totalElements: 1,
      totalPages: 1,
    });
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Morocco');
    expect(text).toContain('Grand Stade');
    expect(text).toContain('Riad Atlas');

    fixture.componentInstance.goToPage(2);
    expect(navigateSpy).toHaveBeenCalledWith([], expect.objectContaining({ queryParams: { page: 2 } }));

    fixture.componentInstance.goToPage(0);
    expect(navigateSpy).toHaveBeenCalledWith([], expect.objectContaining({ queryParams: { page: null } }));
    http.verify();
  });

  it('deletes a trip only after confirmation and reloads the list', async () => {
    const fixture = await render();
    const trip = {
      id: 'trip-1',
      title: 'Rabat trip',
      cityId: 'city-1',
      cityName: 'Rabat',
      startDate: '2030-06-14',
      endDate: '2030-06-16',
      nextMatch: null,
      hotelName: null,
      itemCount: 0,
    };

    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips')).flush({
      content: [trip],
      page: 0,
      size: 9,
      totalElements: 1,
      totalPages: 1,
    });
    fixture.detectChanges();

    const dialog = TestBed.inject(Dialog);
    vi.spyOn(dialog, 'open').mockReturnValueOnce({ closed: of(false) } as ReturnType<Dialog['open']>);
    fixture.componentInstance.deleteTrip(trip);
    http.expectNone('/api/v1/trips/trip-1');

    vi.spyOn(dialog, 'open').mockReturnValueOnce({ closed: of(true) } as ReturnType<Dialog['open']>);
    fixture.componentInstance.deleteTrip(trip);

    const deleteReq = http.expectOne('/api/v1/trips/trip-1');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush(null);
    fixture.detectChanges();

    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips')).flush({
      content: [],
      page: 0,
      size: 9,
      totalElements: 0,
      totalPages: 0,
    });
    http.verify();
  });
});
