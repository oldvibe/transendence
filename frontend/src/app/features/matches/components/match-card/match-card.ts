import { Component, input } from '@angular/core';

@Component({
  selector: 'app-match-card',
  templateUrl: './match-card.html',
  styleUrl: './match-card.scss',
})

export class MatchCard {
  match = input.required<any>();
}
