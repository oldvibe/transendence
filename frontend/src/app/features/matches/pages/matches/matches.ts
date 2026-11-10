import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
// import { API_CONFIG } from '@/core/api/api.config';
import { Match } from '../../models/match.model';
import { MatchCard } from '@/features/matches/components/match-card/match-card';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import {  FormControl, ReactiveFormsModule } from '@angular/forms';
interface MatchPage {
  content: Match[];
}

@Component({
  selector: 'app-matches',
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
  imports: [MatchCard, TextFieldComponent, ReactiveFormsModule],
})

export class Matches {
  matches = signal<Match[]>([]);
  searchControl = new FormControl('', { nonNullable: true });
}
