import { Component, inject, signal } from '@angular/core';
import { CityCard } from '@/features/cities/components/city-card/city-card';
import { CitiesService } from '@/features/cities/cities.service';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { generateRandomCities } from '../../city.model';
@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
  imports: [CityCard, EmptyMessage],
})

export class Cities {

  private readonly citiesService = inject(CitiesService);
  readonly cities = generateRandomCities(10);

}
