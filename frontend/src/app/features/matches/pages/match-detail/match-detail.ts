import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { map, of, shareReplay, switchMap } from 'rxjs';
import { CitiesService } from '@/features/cities/cities.service';
import { CityCard } from '@/features/cities/components/city-card/city-card';
import { MatchCard } from '../../components/match-card/match-card';
import { MatchesService } from '../../matches.service';

@Component({
  selector: 'app-match-detail',
  templateUrl: './match-detail.html',
  imports: [MatchCard, CityCard],
})
export class MatchDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly matches = inject(MatchesService);
  private readonly cities = inject(CitiesService);

  private readonly matchDetail$ = this.route.paramMap.pipe(
    map((params) => params.get('matchId')),
    switchMap((id) => id ? this.matches.getDetail(id) : of(null)),
    shareReplay({ bufferSize: 1, refCount: true }),
  );

  readonly matchDetail = toSignal(this.matchDetail$, { initialValue: null });

  readonly cityDetail = toSignal(
    this.matchDetail$.pipe(
      switchMap((detail) =>
        detail ? this.cities.getDetail(detail.match.location.cityId) : of(null),
      ),
    ),
    { initialValue: null },
  );

}

