import { NgOptimizedImage } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-match-card',
  imports: [NgOptimizedImage, RouterLink],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  homeTeam = input.required<string>();
  awayTeam = input.required<string>();
  homeImage = input.required<string>();
  awayImage = input.required<string>();
  matchDay = input.required<string>();
  matchTime = input.required<string>();
  city = input.required<string>();
  stadium = input.required<string>();
}
