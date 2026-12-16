import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { MatchesService } from '@/features/matches/matches.service';
import { Match } from '@/features/matches/models/match.model';
import { translocoTesting } from '@/testing/transloco-testing';
import { Home } from './home';

const MATCH = {
  id: 'match-1',
  kickoffAt: '2030-06-15T18:00:00Z',
  stage: 'GROUP_STAGE',
  group: 'A',
  status: 'SCHEDULED',
  score: null,
  homeTeam: { id: 'mar', name: 'Morocco', countryCode: 'MAR' },
  awayTeam: { id: 'ned', name: 'Netherlands', countryCode: 'NED' },
  location: { cityId: 'casa', cityName: 'Casablanca', stadiumName: 'Grand Stade' },
} as unknown as Match;

describe('Home upcoming matches', () => {
  const matches = { getPage: vi.fn() };

  async function render() {
    TestBed.configureTestingModule({
      imports: [Home, translocoTesting()],
      providers: [provideRouter([]), { provide: MatchesService, useValue: matches }],
    });
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  beforeEach(() => vi.clearAllMocks());

  it('shows the next matches from the API', async () => {
    matches.getPage.mockReturnValue(of({ content: [MATCH], page: 0, size: 3, totalElements: 1, totalPages: 1 }));

    const page = await render();

    expect(matches.getPage).toHaveBeenCalledWith(expect.objectContaining({ size: 3, sort: 'kickoffAt,asc' }));
    expect(page.querySelectorAll('app-match-card').length).toBe(1);
    expect(page.textContent).toContain('Morocco');
  });

  it('credits the author of the stadium photo', async () => {
    matches.getPage.mockReturnValue(of({ content: [], page: 0, size: 3, totalElements: 0, totalPages: 0 }));

    const page = await render();

    const credit = page.querySelector('a[href*="Moulay_Abdellah_Stadium.jpg"]');
    expect(credit?.textContent).toContain('Reda Benkhadra');
    expect(credit?.textContent).toContain('CC BY-SA 4.0');
  });

  it('offers a retry when the API fails', async () => {
    matches.getPage.mockReturnValue(throwError(() => new Error('offline')));

    const page = await render();

    expect(page.querySelector('app-error-message')).not.toBeNull();
    expect(page.querySelector('app-error-message')?.textContent).not.toContain('errorMessage.');
    expect(page.querySelector('app-match-card')).toBeNull();
  });
});
