import { Component } from '@angular/core';
import { Match, MatchStatus } from '@/features/matches/models/match.model';

@Component({
  selector: 'app-home',
  imports: [],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})

export class Home {
  isLoading = true;
  theme = 'dark';
  matches: Match[] = [];
  cities = ['Marrakesh', 'Casablanca', 'Rabat', 'Agadir'];
}
