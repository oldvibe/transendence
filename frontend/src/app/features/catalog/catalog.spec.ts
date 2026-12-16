import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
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

    await render('hotels', { type: 'RIAD', sort: 'distanceToStadiumKm,asc' });

    expect(api.get).toHaveBeenCalledWith(`${API_CONFIG.BASE_URL}${API_CONFIG.HOTELS}`, {
      page: 0,
      size: 9,
      sort: 'distanceToStadiumKm,asc',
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

  it('says when a hotel price is unavailable and links to its position', async () => {
    api.get.mockReturnValue(of({
      content: [{
        id: 'h', name: 'Riad Kalaa', type: 'RIAD', stars: null, pricePerNight: null, ratingAvg: null,
        address: 'Médina', lat: 34.02, lon: -6.83, distanceToStadiumKm: 8.9,
      }],
      page: 0, size: 9, totalElements: 1, totalPages: 1,
    }));

    const page: HTMLElement = (await render('hotels')).nativeElement;

    expect(page.textContent).toContain('Price unavailable');
    expect(page.textContent).toContain('8.9 km to the stadium');
    expect(page.textContent).not.toMatch(/null|undefined|NaN/);
    expect(page.querySelector<HTMLAnchorElement>('a[href*="google.com/maps"]')?.href).toContain('34.02%2C-6.83');
  });

  it('offers only restaurant sort orders that the API accepts', async () => {
    api.get.mockReturnValue(of({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 }));

    const page = (await render('restaurants')).componentInstance;

    // RestaurantController.SORT_ALIASES: any other property is answered with a 400.
    const accepted = ['name', 'ratingAvg', 'distanceToStadiumKm'];
    expect(page.sortValues()).toContain(page.filters().sort);
    expect(page.sortValues().filter((sort) => !accepted.includes(sort.split(',')[0]))).toEqual([]);
  });

  it('searches restaurants by name through the URL', async () => {
    api.get.mockReturnValue(of({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 }));
    const fixture = await render('restaurants', { search: ' fassia ' });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    expect(api.get).toHaveBeenLastCalledWith(
      `${API_CONFIG.BASE_URL}${API_CONFIG.RESTAURANTS}`,
      expect.objectContaining({ search: 'fassia' }),
    );
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input[type=search]');
    expect(input.value).toBe('fassia');

    vi.useFakeTimers();
    try {
      input.value = 'mounia ';
      input.dispatchEvent(new Event('input'));
      expect(navigate).not.toHaveBeenCalled();
      vi.advanceTimersByTime(300);
    } finally {
      vi.useRealTimers();
    }
    expect(navigate).toHaveBeenCalledWith([], expect.objectContaining({
      queryParams: { search: 'mounia', page: null },
    }));
  });

  it('has no name search where the API does not offer one', async () => {
    api.get.mockReturnValue(of({ content: [], page: 0, size: 9, totalElements: 0, totalPages: 0 }));
    const fixture = await render('hotels', { search: 'riad' });

    expect(fixture.nativeElement.querySelector('input[type=search]')).toBeNull();
    expect(api.get.mock.lastCall?.[1]).not.toHaveProperty('search');
    expect(fixture.componentInstance.hasFilters()).toBe(false);
  });

  it('shows an error when the catalog request fails', async () => {
    api.get.mockReturnValue(throwError(() => new Error('request failed')));

    const fixture = await render('hotels');
    const page = fixture.componentInstance;

    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
});
