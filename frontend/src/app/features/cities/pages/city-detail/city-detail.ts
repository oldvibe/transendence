import { Component, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap } from 'rxjs';
import { CitiesService } from '../../cities.service';

@Component({
  selector: 'app-city-detail',
  imports: [RouterLink, DecimalPipe],
  templateUrl: './city-detail.html',
  styleUrl: './city-detail.scss',
})
export class CityDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly citiesService = inject(CitiesService);

  readonly city = toSignal(
    this.route.paramMap.pipe(
      switchMap((params) => {
        const id = params.get('cityId');
        return id ? this.citiesService.getDetail(id) : of(null);
      }),
      catchError(() => of(null)),
    ),
    { initialValue: null },
  );
}