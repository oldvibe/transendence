import { Component, computed, inject } from '@angular/core';
import { CityCard } from '../../components/city-card/city-card';
import { GridPlaceholder } from '../../components/grid-placeholder/grid-placeholder';
import { CitiesService } from '../../cities.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-cities',
  imports: [CityCard, GridPlaceholder, TranslocoDirective],
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
})

export class Cities {
  private readonly citiesService = inject(CitiesService);
  readonly cities = computed(() => this.citiesService.cities());
  readonly hasCities = computed(() => this.cities().length > 0);
}
