import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Match } from '@/features/matches/models/match.model';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { MatchCard } from './match-card';

describe('match card', () => {
  const match: Match = {
    id: 'm',
    matchCode: 'WC30-M01',
    kickoffAt: '2030-06-13T18:00:00Z',
    stage: 'GROUP_STAGE',
    status: 'SCHEDULED',
    group: null,
    score: null,
    homeTeam: null,
    awayTeam: null,
    location: { cityId: 'c', cityName: 'Casablanca', stadiumName: 'Grand Stade Hassan II' },
  };

  function render(value: Match): string {
    TestBed.configureTestingModule({ imports: [MatchCard, translocoTesting()], providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(MatchCard);
    fixture.componentRef.setInput('match', value);
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }

  it('labels a sample fixture', () => {
    expect(render({ ...match, demo: true })).toContain('Sample fixture');
  });

  it('does not label a real fixture', () => {
    expect(render({ ...match, demo: false })).not.toContain('Sample fixture');
  });
});
