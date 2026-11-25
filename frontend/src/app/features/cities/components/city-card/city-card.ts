import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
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
  readonly city = input.required<City>();
  readonly cityDetailUrl = () => APP_ROUTES.cityDetail(this.city().id);
}
