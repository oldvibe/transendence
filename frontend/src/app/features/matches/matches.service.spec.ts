import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { vi } from 'vitest';
import { ApiClient } from '@/core/api/client/api-client.service';
import { Match, MatchDetails } from './models/match.model';
import { MatchesService } from './matches.service';

const match: Match = {
  id: 'match-1',
  matchCode: 'M1',
  kickoffAt: '2030-06-14T18:00:00Z',
  stage: 'GROUP_STAGE',
  group: 'A',
  status: 'SCHEDULED',
  score: null,
  homeTeam: { id: 'team-1', name: 'Morocco', countryCode: 'MAR' },
  awayTeam: { id: 'team-2', name: 'Argentina', countryCode: 'ARG' },
  location: {
    cityId: 'city-1',
    cityName: 'Casablanca',
    stadiumName: 'Mohammed V Stadium',
  },
};

describe('MatchesService', () => {
  let api: {
    get: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    api = { get: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        MatchesService,
        { provide: ApiClient, useValue: api },
      ],
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('requests a matches page with the provided query parameters', async () => {
    const response = { content: [match], page: 0, size: 12, totalElements: 1, totalPages: 1 };
    api.get.mockReturnValue(of(response));
    const service = TestBed.inject(MatchesService);
    const params = {
      cityId: 'city-1',
      dateFrom: '2030-06-14',
      dateTo: '2030-06-16',
      size: 12,
      sort: 'kickoffAt,asc',
    };

    await expect(firstValueFrom(service.getPage(params))).resolves.toEqual(response);
    expect(api.get).toHaveBeenCalledWith('/api/v1/matches', params);
  });

  it('requests match details with an encoded id', async () => {
    const detail: MatchDetails = { match, goals: [], lineups: [] };
    api.get.mockReturnValue(of(detail));
    const service = TestBed.inject(MatchesService);

    await expect(
      firstValueFrom(service.getDetail('match/with spaces')),
    ).resolves.toEqual(detail);
    expect(api.get).toHaveBeenCalledWith(
      '/api/v1/matches/match%2Fwith%20spaces',
    );
  });
});
