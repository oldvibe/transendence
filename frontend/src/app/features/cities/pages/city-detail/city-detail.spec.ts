import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CitiesService } from '../../cities.service';
import { MatchesService } from '@/features/matches/matches.service';
import { CityDetail } from './city-detail';

describe('city detail', () => {
  const emptyPage = { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 };
  it('loads the selected city and its related catalog data', () => {
    const getDetail = vi.fn(() => of({ id: 'city-1', slug: 'rabat', name: 'Rabat', stadiumName: 'Stadium', lat: 34, lon: -6, imageUrl: '/rabat.jpg', stadiumLat: 33.96, stadiumLon: -6.89, stadiumStatus: 'OPERATIONAL' }));
    const getHotels = vi.fn(() => of(emptyPage));
    const getPlaces = vi.fn(() => of({
      ...emptyPage,
      content: [
        { id: 'place-1', cityId: 'city-1', type: 'ATTRACTION' as const, name: 'Kasbah', address: 'Old town', lat: 34.1, lon: -6.9, startsAt: null, endsAt: null, imageUrl: null },
        { id: 'place-2', cityId: 'city-1', type: 'EVENT' as const, name: 'Unknown location', address: null, lat: null, lon: null, startsAt: null, endsAt: null, imageUrl: null },
      ],
    }));
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ cityId: 'city-1' })) } },
      { provide: CitiesService, useValue: { getDetail, getHotels, getPlaces, getRestaurants: () => of(emptyPage), getTransport: () => of(emptyPage) } },
      { provide: MatchesService, useValue: { getPage: () => of(emptyPage) } },
    ] });
    const page = TestBed.runInInjectionContext(() => new CityDetail());
    expect(getDetail).toHaveBeenCalledWith('city-1');
    expect(getHotels).toHaveBeenCalledWith('city-1');
    expect(page.city()?.name).toBe('Rabat');
    expect(page.locations().map((location) => location.name)).toEqual(['Stadium', 'Kasbah']);
    const stadium = page.locations()[0];
    expect(stadium.imageUrl).toBeNull();
    expect(page.googleMapsUrl(stadium)).toContain(encodeURIComponent('33.96,-6.89'));
    expect(page.googleMapsUrl(page.locations()[1])).toBe(
      `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent('34.1,-6.9')}`,
    );
    expect(page.gallery().map((photo) => photo.src)).toEqual(['/assets/images/cities/rabat-hassan-tower.webp', '/assets/images/cities/rabat-kasbah-udayas.webp']);
  });
  it('exposes an error when the city cannot be loaded', () => {
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ cityId: 'missing' })) } },
      { provide: CitiesService, useValue: { getDetail: () => throwError(() => new Error('not found')) } },
      { provide: MatchesService, useValue: {} },
    ] });
    const page = TestBed.runInInjectionContext(() => new CityDetail());
    expect(page.state().status).toBe('error');
  });
});
