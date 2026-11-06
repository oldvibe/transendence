import { NgOptimizedImage } from '@angular/common';
import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

@Component({
  selector: 'app-match-card',
  imports: [NgOptimizedImage, RouterLink],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  readonly matchesUrl = inject(NavigationService).to(APP_ROUTES.matches);

  homeTeam = input.required<string>();
  awayTeam = input.required<string>();
  homeImage = input.required<string>();
  awayImage = input.required<string>();
  matchDay = input.required<string>();
  matchTime = input.required<string>();
  city = input.required<string>();
  stadium = input.required<string>();
}
