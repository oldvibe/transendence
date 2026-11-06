import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

@Component({
  selector: 'app-city-card',
  imports: [RouterLink],
  templateUrl: './city-card.html',
  styleUrl: './city-card.scss',
  standalone: true
})

export class CityCard {
  readonly citiesUrl = inject(NavigationService).to(APP_ROUTES.cities);

  cityName = input.required<string>();
  cityImage = input.required<string>();
  imagePlace = input.required<string>();
  description = input.required<string>();
  isWorldCupHost = input.required<boolean>();
}
