import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { signal } from '@angular/core';
import { LanguageService } from '@/core/services/language.service';
import { Catalog } from './catalog';

describe('catalog browser', () => {
  let page: Catalog;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(),
      { provide: LanguageService, useValue: { locale: signal('ar') } },
      { provide: ActivatedRoute, useValue: { snapshot: { data: { category: 'places' }, queryParamMap: convertToParamMap({ cityId: 'city-1' }) } } }] });
    page = TestBed.runInInjectionContext(() => new Catalog());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('uses the route category and city for the first search', () => {
    page.ngOnInit();
    http.expectOne(r => r.url === '/api/v1/cities').flush({ content: [] });
    const request = http.expectOne(r => r.url === '/api/v1/places');
    expect(request.request.params.get('cityId')).toBe('city-1');
    expect(request.request.params.get('lang')).toBe('ar');
    expect(request.request.params.get('sort')).toBe('name,asc');
    expect(request.request.params.get('page')).toBe('0');
    request.flush({ content: [], page: 0, size: 9, totalPages: 0, totalElements: 0 });
    expect(page.loading()).toBe(false);
  });

  it('cancels an older search when the category changes', () => {
    page.search();
    const old = http.expectOne(r => r.url === '/api/v1/hotels');
    page.category = 'transport';
    page.search(1);
    expect(old.cancelled).toBe(true);
    const current = http.expectOne(r => r.url === '/api/v1/transport');
    expect(current.request.params.get('page')).toBe('1');
    current.flush({ content: [{ id: '1', name: 'Tram T1' }], page: 1, size: 9, totalPages: 2, totalElements: 10 });
    expect(page.result()?.content[0].name).toBe('Tram T1');
  });

  it('shows an error when the search fails', () => {
    page.search();
    http.expectOne(r => r.url === '/api/v1/hotels').flush({}, { status: 500, statusText: 'Error' });
    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
});
