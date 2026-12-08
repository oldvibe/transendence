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
      { provide: LanguageService, useValue: {
        locale: signal('fr'),
        languages: [{ code: 'fr', region: 'FR' }],
      } },
      { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap({ cityId: 'city-1' }) } } }] });
    page = TestBed.runInInjectionContext(() => new Restaurants());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('requests filters, sorting and pagination from the catalog API', () => {
    page.ngOnInit();
    http.expectOne(r => r.urlWithParams.startsWith('/api/v1/cities?')).flush({ content: [] });
    const initial = http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const initialParams = new URLSearchParams(initial.request.urlWithParams.split('?')[1]);
    expect(initialParams.get('cityId')).toBe('city-1');
    expect(initial.request.headers.get('Accept-Language')).toBe('fr-FR');
    initial.flush({ content: [], page: 0, totalPages: 2, totalElements: 10 });
    page.text = '  tagine  '; page.cuisine = 'MOROCCAN'; page.minRating = '4'; page.sort = 'ratingAvg,desc'; page.search(1);
    const request = http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('cuisine')).toBe('MOROCCAN');
    expect(params.get('search')).toBe('tagine');
    expect(params.get('minRating')).toBe('4');
    expect(params.get('sort')).toBe('ratingAvg,desc');
    expect(params.get('page')).toBe('1');
    request.flush({ content: [{ id: '1', name: 'Example' }], page: 1, totalPages: 2, totalElements: 10 });
    expect(page.result()?.content[0].name).toBe('Example');
  });
  it('shows an error when search fails', () => {
    page.search();
    http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?')).flush({}, { status: 500, statusText: 'Error' });
    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
  it('omits a blank search and resets to the first page', () => {
    page.text = '   ';
    page.page = 3;
    page.search();
    const request = http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.has('search')).toBe(false);
    expect(params.get('page')).toBe('0');
    request.flush({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  });
  it('cancels an older search when a newer search starts', () => {
    page.text = 'old'; page.search();
    const old = http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    page.text = 'new'; page.search();
    expect(old.cancelled).toBe(true);
    const current = http.expectOne(r => r.urlWithParams.startsWith('/api/v1/restaurants?'));
    current.flush({ content: [{ id: '1', name: 'New' }], page: 0, totalPages: 1, totalElements: 1 });
    expect(page.result()?.content[0].name).toBe('New');
  });
});
