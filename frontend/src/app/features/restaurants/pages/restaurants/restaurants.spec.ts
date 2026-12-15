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

  it('sends trimmed search, cuisine, minimum rating, sorting and pagination', async () => {
    await render({
      search: '  tagine  ',
      cuisine: 'MOROCCAN',
      minRating: '4.0',
      sort: 'ratingAvg,desc',
      page: '1',
    });

    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('search')).toBe('tagine');
    expect(params.get('cuisine')).toBe('MOROCCAN');
    expect(params.get('minRating')).toBe('4.0');
    expect(params.get('sort')).toBe('ratingAvg,desc');
    expect(params.get('page')).toBe('1');

    request.flush({ content: [{ id: '1', name: 'Example' }], page: 1, totalPages: 2, totalElements: 10 });
    http.verify();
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
