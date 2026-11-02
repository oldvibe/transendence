import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-city-card',
  imports: [RouterLink],
  templateUrl: './city-card.html',
  styleUrl: './city-card.scss',
  standalone: true
})

export class CityCard {
  cityName = input.required<string>();
  cityImage = input.required<string>();
  imagePlace = input.required<string>();
  description = input.required<string>();
  isWorldCupHost = input.required<boolean>();
}
