import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ApiClient } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { CitiesService } from '@/features/cities/cities.service';
import { translocoTesting } from '../../testing/transloco-testing';
import { Catalog } from './catalog';

describe('Catalog', () => {
  const api = { get: vi.fn() };

  async function render(
    category: string,
    queryParams: Record<string, string> = {},
  ): Promise<ComponentFixture<Catalog>> {
    TestBed.configureTestingModule({
      imports: [Catalog, translocoTesting()],
      providers: [
        provideRouter([]),
        { provide: ApiClient, useValue: api },
        { provide: CitiesService, useValue: { cities: () => [] } },
        {
          provide: LanguageService,
          useValue: { locale: () => 'en', languages: [{ code: 'en', region: 'US' }] },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            data: of({ category }),
            queryParamMap: of(convertToParamMap(queryParams)),
            snapshot: {
              data: { category },
              queryParamMap: convertToParamMap(queryParams),
            },
          },
        },
      ],
    });

    const fixture = TestBed.createComponent(Catalog);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    api.get.mockReset();
  });

  it('loads the selected category with the city filter from the URL', async () => {
    const results = {
      content: [{ id: 'place-1', name: 'Old Town', type: 'ATTRACTION' }],
      page: 0,
      size: 9,
      totalElements: 1,
      totalPages: 1,
    };
    api.get.mockReturnValue(of(results));

    const fixture = await render('places', { cityId: 'city-1' });
    const page = fixture.componentInstance;

    expect(api.get).toHaveBeenCalledWith(`${API_CONFIG.BASE_URL}${API_CONFIG.PLACES}`, {
      page: 0,
      size: 9,
      sort: 'name,asc',
      cityId: 'city-1',
    });
    expect(page.category()).toBe('places');
    expect(page.result()).toEqual(results);
    expect(page.loading()).toBe(false);
  });

  it('sends hotel type and sort filters', async () => {
    api.get.mockReturnValue(of({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 }));

    await render('hotels', { type: 'RIAD', sort: 'pricePerNight,asc' });

    expect(api.get).toHaveBeenCalledWith(`${API_CONFIG.BASE_URL}${API_CONFIG.HOTELS}`, {
      page: 0,
      size: 9,
      sort: 'pricePerNight,asc',
      type: 'RIAD',
    });
  });

  it('sends transport modes as the mode parameter', async () => {
    api.get.mockReturnValue(of({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 }));

    await render('transport', { type: 'TRAIN' });

    expect(api.get).toHaveBeenCalledWith(`${API_CONFIG.BASE_URL}${API_CONFIG.TRANSPORT}`, {
      page: 0,
      size: 9,
      sort: 'name,asc',
      mode: 'TRAIN',
    });
  });

  it('loads the restaurants category with the city filter from the URL', async () => {
    const results = {
      content: [{ id: 'restaurant-1', name: 'Restaurant 1', cuisine: 'MOROCCAN' }],
      page: 0,
      size: 9,
      totalElements: 1,
      totalPages: 1,
    };
    api.get.mockReturnValue(of(results));

    const fixture = await render('restaurants', { cityId: 'city-1' });
    const page = fixture.componentInstance;

    expect(api.get).toHaveBeenCalledWith(`${API_CONFIG.BASE_URL}${API_CONFIG.RESTAURANTS}`, {
      page: 0,
      size: 9,
      sort: 'name,asc',
      cityId: 'city-1',
    });
    expect(page.category()).toBe('restaurants');
    expect(page.result()).toEqual(results);
    expect(page.loading()).toBe(false);
  });

  it('shows an error when the catalog request fails', async () => {
    api.get.mockReturnValue(throwError(() => new Error('request failed')));

    const fixture = await render('hotels');
    const page = fixture.componentInstance;

    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
});
