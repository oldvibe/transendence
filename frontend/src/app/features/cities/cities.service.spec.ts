import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { firstValueFrom, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ApiClient } from '@/core/api/client/api-client.service';
import { LanguageService } from '@/core/services/language.service';
import { City, CityDetail } from './city.model';
import { CitiesService } from './cities.service';

const city: City = {
  id: 'rabat',
  name: 'Rabat',
  slug: 'rabat',
  stadiumName: 'Prince Moulay Abdellah Stadium',
  stadiumCapacity: 68000,
  matchCount: 2,
  lat: 34.02,
  lon: -6.84,
  imageUrl: null,
};

describe('CitiesService', () => {
  const locale = signal<'en' | 'fr' | 'ar'>('en');
  let api: {
    get: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    locale.set('en');
    api = { get: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        CitiesService,
        { provide: ApiClient, useValue: api },
        { provide: LanguageService, useValue: { locale } },
      ],
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('loads the first page of cities', async () => {
    api.get.mockReturnValue(of({ content: [city] }));

    const service = TestBed.inject(CitiesService);

    await vi.waitFor(() => expect(service.cities()).toEqual([city]));
    expect(api.get).toHaveBeenCalledWith('/api/v1/cities', { page: 0, size: 6 });
  });

  it('reloads cities when the language changes', async () => {
    api.get.mockReturnValue(of({ content: [city] }));
    const service = TestBed.inject(CitiesService);

    await vi.waitFor(() => expect(service.cities()).toEqual([city]));
    locale.set('fr');
    await Promise.resolve();

    await vi.waitFor(() => expect(api.get).toHaveBeenCalledTimes(2));
  });

  it('falls back to an empty list when loading fails', async () => {
    const error = new Error('request failed');
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    api.get.mockReturnValue(throwError(() => error));

    const service = TestBed.inject(CitiesService);

    await vi.waitFor(() => expect(console.error).toHaveBeenCalledWith('Error fetching cities:', error));
    expect(service.cities()).toEqual([]);
  });

  it('requests the best-rated hotels and restaurants of a city', () => {
    api.get.mockReturnValue(of({ content: [] }));
    const service = TestBed.inject(CitiesService);

    service.getHotels('rabat');
    service.getRestaurants('rabat');

    const params = { cityId: 'rabat', size: 3, sort: 'distanceToStadiumKm,asc' };
    expect(api.get).toHaveBeenCalledWith('/api/v1/hotels', params);
    expect(api.get).toHaveBeenCalledWith('/api/v1/restaurants', params);
  });

  it('requests city details with an encoded id', async () => {
    const detail: CityDetail = {
      ...city,
      description: 'Capital city',
      stadiumLat: 33.96,
      stadiumLon: -6.89,
      stadiumStatus: 'OPERATIONAL',
    };
    api.get.mockReturnValue(of(detail));
    const service = TestBed.inject(CitiesService);

    await expect(firstValueFrom(service.getDetail('city/with spaces'))).resolves.toEqual(detail);
    expect(api.get).toHaveBeenCalledWith('/api/v1/cities/city%2Fwith%20spaces');
  });
});
