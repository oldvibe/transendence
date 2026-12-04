import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LanguageService } from '@/core/services/language.service';
import { Trips } from './trips';

describe('trips', () => {
  let page: Trips;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), { provide: LanguageService, useValue: { locale: signal('en') } }] });
    page = TestBed.runInInjectionContext(() => new Trips());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('loads trips with pagination and selected language', () => {
    page.load(1);
    const request = http.expectOne(r => r.url === '/api/v1/trips');
    expect(request.request.params.get('page')).toBe('1');
    expect(request.request.params.get('lang')).toBe('en');
    request.flush({ content: [], totalPages: 2 });
    expect(page.tripTotalPages).toBe(2);
  });
  it('sends explicitly cleared optional fields when editing an item', () => {
    page.selected.set({ id: 'trip', cityId: 'city', title: 'Trip', cityName: 'City', startDate: '2030-06-01', endDate: '2030-06-02', days: [] });
    page.saveItem({ id: 'item', date: '2030-06-01', title: 'Note', note: '', time: '', position: 0 });
    const request = http.expectOne('/api/v1/trips/trip/items/item');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ date: '2030-06-01', time: null, note: null });
    request.flush({});
    http.expectOne(r => r.url === '/api/v1/trips/trip').flush({ id: 'trip', cityId: 'city', title: 'Trip', cityName: 'City', startDate: '2030-06-01', endDate: '2030-06-02', days: [] });
    http.expectOne(r => r.url === '/api/v1/trips').flush({ content: [], totalPages: 0 });
  });
});
