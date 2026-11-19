import { Component, inject } from '@angular/core';
import { CitiesService } from '@/features/cities/cities.service';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { generateRandomCities } from '../../city.model';
@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
  imports: [EmptyMessage],
})

export class Cities {

  private readonly citiesService = inject(CitiesService);
  readonly cities = generateRandomCities(10);

}
