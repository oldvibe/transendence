import { NgOptimizedImage } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { Match } from '@/features/matches/models/match.model';

@Component({
  selector: 'app-match-card',
  imports: [NgOptimizedImage, RouterLink],
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  readonly matchesUrl = inject(NavigationService).to(APP_ROUTES.matches);

  match = input.required<any>();
}
