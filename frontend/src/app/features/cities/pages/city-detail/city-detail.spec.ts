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
    const getDetail = vi.fn(() => of({ id: 'city-1', slug: 'rabat', name: 'Rabat', stadiumName: 'Stadium', lat: 34, lon: -6, imageUrl: null }));
    const getHotels = vi.fn(() => of(emptyPage));
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ cityId: 'city-1' })) } },
      { provide: CitiesService, useValue: { getDetail, getHotels, getPlaces: () => of(emptyPage), getRestaurants: () => of(emptyPage), getTransport: () => of(emptyPage) } },
      { provide: MatchesService, useValue: { getPage: () => of(emptyPage) } },
    ] });
    const page = TestBed.runInInjectionContext(() => new CityDetail());
    expect(getDetail).toHaveBeenCalledWith('city-1');
    expect(getHotels).toHaveBeenCalledWith('city-1');
    expect(page.city()?.name).toBe('Rabat');
    expect(page.gallery()).toEqual(['/assets/images/cities/rabat1.jpeg', '/assets/images/cities/rabat.jpg']);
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
