/**
 * ============================================================================
 * Mini Documentation — trips.spec.ts
 * ============================================================================
 * Purpose:
 *   Unit tests for the `Trips` list page component.
 *
 * What Is Tested:
 *   1. Initial load fetches page 0 (size 9) with `Accept-Language: en-US`
 *      and renders the empty state when `content` is empty.
 *   2. Reading `?page=1` from the URL requests page 1 and renders trip cards.
 *   3. Server errors (HTTP 500) set `error() === true` and `loading() === false`.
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
import { Trips } from './trips';

describe('trips list', () => {
  let http: HttpTestingController;

  /**
   * Helper to mount the `Trips` component with fake router, fake HTTP,
   * English locale, and optional URL query parameters (like `{ page: '1' }`).
   */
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

    // Expect one GET request to `/api/v1/trips?page=0&size=9`.
    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('9');
    expect(request.request.headers.get('Accept-Language')).toBe('en-US');

    // Simulate an empty response from the backend.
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

    // Simulate a backend response with 1 trip card on page 1.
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

    // Simulate a 500 server error.
    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/trips'))
      .flush({}, { status: 500, statusText: 'Error' });
    fixture.detectChanges();

    expect(fixture.componentInstance.error()).toBe(true);
    expect(fixture.componentInstance.loading()).toBe(false);
    http.verify();
  });
});
