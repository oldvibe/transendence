import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { APP_ROUTES } from '@/app-routes';
import { CityCard } from '../../components/city-card/city-card';
import { GridPlaceholder } from '../../components/grid-placeholder/grid-placeholder';
import { CitiesService } from '../../cities.service';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-cities',
  imports: [CityCard, GridPlaceholder, EmptyMessage, ErrorMessage, RouterLink, TranslocoDirective],
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
})

export class Cities {
  private readonly citiesService = inject(CitiesService);
  readonly cities = computed(() => this.citiesService.cities());
  readonly hasCities = computed(() => this.cities().length > 0);
  readonly loadState = this.citiesService.loadState.asReadonly();
  readonly matchesUrl = APP_ROUTES.matches;
  readonly retry = () => this.citiesService.reload();
  readonly currentPage = this.citiesService.currentPage;
  readonly pageSize = this.citiesService.pageSize;
}
