import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
// import { CityCard } from '@/features/cities/components/city-card/city-card';
// import { MatchCard } from '@/features/matches/components/match-card/match-card';
// import { Match } from '@/features/matches/models/match.model';

@Component({
  selector: 'app-home',
  imports: [/*CityCard, MatchCard,*/ TranslocoDirective],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})

export class Home {
  isLoading = true;
  theme = 'dark';

}

