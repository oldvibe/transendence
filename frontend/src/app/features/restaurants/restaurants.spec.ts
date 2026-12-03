import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { signal } from '@angular/core';
import { LanguageService } from '@/core/services/language.service';
import { Restaurants } from './restaurants';

describe('restaurant search', () => {
  let page: Restaurants;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(),
      { provide: LanguageService, useValue: { locale: signal('fr') } },
      { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap({ cityId: 'city-1' }) } } }] });
    page = TestBed.runInInjectionContext(() => new Restaurants());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('requests filters, sorting and pagination from the catalog API', () => {
    page.ngOnInit();
    http.expectOne(r => r.url === '/api/v1/cities').flush({ content: [] });
    const initial = http.expectOne(r => r.url === '/api/v1/restaurants');
    expect(initial.request.params.get('cityId')).toBe('city-1');
    expect(initial.request.params.get('lang')).toBe('fr');
    initial.flush({ content: [], page: 0, totalPages: 2, totalElements: 10 });
    page.cuisine = 'MOROCCAN'; page.minRating = '4'; page.sort = 'ratingAvg,desc'; page.search(1);
    const request = http.expectOne(r => r.url === '/api/v1/restaurants');
    expect(request.request.params.get('cuisine')).toBe('MOROCCAN');
    expect(request.request.params.get('minRating')).toBe('4');
    expect(request.request.params.get('sort')).toBe('ratingAvg,desc');
    expect(request.request.params.get('page')).toBe('1');
    request.flush({ content: [{ id: '1', name: 'Example' }], page: 1, totalPages: 2, totalElements: 10 });
    expect(page.result()?.content[0].name).toBe('Example');
  });
  it('shows an error when search fails', () => {
    page.search();
    http.expectOne(r => r.url === '/api/v1/restaurants').flush({}, { status: 500, statusText: 'Error' });
    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
});
