import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
// import { API_CONFIG } from '@/core/api/api.config';
import { Match } from '../../models/match.model';
import { MatchCard } from '@/features/matches/components/match-card/match-card';


interface MatchPage {
  content: Match[];
}

@Component({
  selector: 'app-matches',
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
  imports: [MatchCard],
})

export class Matches {
  private readonly http = inject(HttpClient);
  matches = signal<Match[]>([]);

}