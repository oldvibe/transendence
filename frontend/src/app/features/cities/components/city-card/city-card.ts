import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { TranslocoDirective } from '@jsverse/transloco';
import { City } from '../../city.model';

@Component({
  selector: 'app-city-card',
  imports: [RouterLink, TranslocoDirective],
  templateUrl: './city-card.html',
  styleUrl: './city-card.scss',
  standalone: true
})

export class CityCard {
  readonly city = input.required<City>();
  readonly cityDetailUrl = () => APP_ROUTES.cityDetail(this.city().id);
  readonly matchesUrl = APP_ROUTES.matches;
}
