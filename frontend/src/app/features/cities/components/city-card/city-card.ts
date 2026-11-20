import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { City } from '../../city.model';

@Component({
  selector: 'app-city-card',
  imports: [RouterLink],
  templateUrl: './city-card.html',
  styleUrl: './city-card.scss',
  standalone: true
})

export class CityCard {
  readonly citiesUrl = inject(NavigationService).to(APP_ROUTES.cities);

  readonly city = input.required<City>();

  readonly isWorldcupHost = () => this.city().matchCount > 0;
}
