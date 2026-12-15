import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { translocoTesting } from '../../testing/transloco-testing';
import { Restaurants } from './restaurants';

describe('restaurant search', () => {
  let http: HttpTestingController;

  async function render(queryParams: Record<string, string> = {}): Promise<ComponentFixture<Restaurants>> {
    TestBed.configureTestingModule({
      imports: [Restaurants, translocoTesting()],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CitiesService, useValue: { cities: () => [] } },
        {
          provide: LanguageService,
          useValue: { locale: signal('fr'), languages: [{ code: 'fr', region: 'FR' }] },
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
    const fixture = TestBed.createComponent(Restaurants);
    fixture.detectChanges();
    await fixture.whenStable();
    return fixture;
  }

  it('requests the city filter from the URL with the active language', async () => {
    await render({ cityId: 'city-1' });

    const initial = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(initial.request.urlWithParams.split('?')[1]);
    expect(params.get('cityId')).toBe('city-1');
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('6');
    expect(params.get('sort')).toBe('name,asc');
    expect(initial.request.headers.get('Accept-Language')).toBe('fr-FR');

    initial.flush({ content: [], page: 0, totalPages: 1, totalElements: 0 });
    http.verify();
  });

  it('sends trimmed search, cuisine, sorting and pagination', async () => {
    await render({
      search: '  tagine  ',
      cuisine: 'MOROCCAN',
      sort: 'distanceToStadiumKm,asc',
      page: '1',
    });

    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('search')).toBe('tagine');
    expect(params.get('cuisine')).toBe('MOROCCAN');
    expect(params.get('sort')).toBe('distanceToStadiumKm,asc');
    expect(params.get('page')).toBe('1');

    request.flush({ content: [{ id: '1', name: 'Example' }], page: 1, totalPages: 2, totalElements: 10 });
    http.verify();
  });

  it('ignores a rating sort from an old link', async () => {
    await render({ sort: 'ratingAvg,desc', minRating: '4.0' });

    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('sort')).toBe('name,asc');
    expect(params.has('minRating')).toBe(false);
  });

  it('links each restaurant to its own position and shows no empty value', async () => {
    const fixture = await render();
    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?')).flush({
      content: [
        {
          id: '1', cityId: 'c', name: 'Café Clock', cuisine: 'MOROCCAN', priceRange: null, ratingAvg: null,
          ratingCount: 0, address: '7 Derb Magana', lat: 34.0619, lon: -4.9829, distanceToStadiumKm: 6.65, imageUrl: null,
        },
        {
          id: '2', cityId: 'c', name: 'No position', cuisine: 'MOROCCAN', priceRange: null, ratingAvg: null,
          ratingCount: 0, address: null, lat: null, lon: null, distanceToStadiumKm: null, imageUrl: null,
        },
      ],
      page: 0, size: 6, totalPages: 1, totalElements: 2,
    });
    fixture.detectChanges();

    const page: HTMLElement = fixture.nativeElement;
    const links = [...page.querySelectorAll<HTMLAnchorElement>('a[href*="google.com/maps"]')];
    expect(links.map((link) => link.href)).toEqual([
      'https://www.google.com/maps/search/?api=1&query=34.0619%2C-4.9829',
    ]);
    expect(page.textContent).not.toMatch(/null|undefined|NaN/);
  });

  it('shows an error when the request fails', async () => {
    const fixture = await render();

    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?'))
      .flush({}, { status: 500, statusText: 'Error' });

    expect(fixture.componentInstance.error()).toBe(true);
    expect(fixture.componentInstance.loading()).toBe(false);
    http.verify();
  });
});
