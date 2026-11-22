import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { ApiClient } from '@/core/api/client/api-client.service';
import { LanguageService } from '@/core/services/language.service';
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
  const locale = signal<'en' | 'fr' | 'ar'>('en');
  let api: {
    get: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    locale.set('en');
    api = { get: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        MatchesService,
        { provide: ApiClient, useValue: api },
        { provide: LanguageService, useValue: { locale } },
      ],
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('loads the first page of matches', async () => {
    api.get.mockReturnValue(of({ content: [match] }));

    const service = TestBed.inject(MatchesService);

    await vi.waitFor(() => expect(service.matches()).toEqual([match]));
    expect(api.get).toHaveBeenCalledWith('/api/v1/matches', { page: 0, size: 10 });
  });

  it('reloads matches when the language changes', async () => {
    api.get.mockReturnValue(of({ content: [match] }));
    const service = TestBed.inject(MatchesService);

    await vi.waitFor(() => expect(service.matches()).toEqual([match]));
    locale.set('fr');
    await Promise.resolve();

    await vi.waitFor(() => expect(api.get).toHaveBeenCalledTimes(2));
  });

  it('falls back to an empty list when loading fails', async () => {
    const error = new Error('request failed');
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    api.get.mockReturnValue(throwError(() => error));

    const service = TestBed.inject(MatchesService);

    await vi.waitFor(() =>
      expect(console.error).toHaveBeenCalledWith('Error fetching matches:', error),
    );
    expect(service.matches()).toEqual([]);
    expect(service.isLoading()).toBe(false);
    expect(service.loadError()).toBe(error);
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
