import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ApiClient } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { Catalog } from './catalog';

describe('Catalog', () => {
  const api = { get: vi.fn() };
  let page: Catalog;

  beforeEach(() => {
    api.get.mockReset();
    TestBed.configureTestingModule({
      providers: [
        { provide: ApiClient, useValue: api },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              data: { category: 'places' },
              queryParamMap: convertToParamMap({ cityId: 'city-1' }),
            },
          },
        },
      ],
    });
    page = TestBed.runInInjectionContext(() => new Catalog());
  });

  it('loads the selected category through ApiClient with its city filter', () => {
    const results = {
      content: [{ id: 'place-1', name: 'Old Town', type: 'ATTRACTION' }],
      page: 0,
      size: 9,
      totalElements: 1,
      totalPages: 1,
    };
    api.get.mockReturnValueOnce(of({ content: [] })).mockReturnValueOnce(of(results));

    page.ngOnInit();

    expect(api.get).toHaveBeenNthCalledWith(1, `${API_CONFIG.BASE_URL}${API_CONFIG.CITIES}`, { size: 100 });
    expect(api.get).toHaveBeenNthCalledWith(2, `${API_CONFIG.BASE_URL}${API_CONFIG.PLACES}`, {
      page: 0,
      size: 9,
      sort: 'name,asc',
      cityId: 'city-1',
    });
    expect(page.result()).toEqual(results);
    expect(page.loading()).toBe(false);
  });

  it('shows an error when the selected catalog request fails', () => {
    api.get.mockReturnValueOnce(of({ content: [] })).mockReturnValueOnce(throwError(() => new Error('request failed')));

    page.ngOnInit();

    expect(page.error()).toBe(true);
    expect(page.loading()).toBe(false);
  });
});
