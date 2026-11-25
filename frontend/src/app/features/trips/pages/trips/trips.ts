import { Component, inject, signal } from '@angular/core';
import { TripsService } from '../../trips.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-trips',
    imports: [TranslocoDirective],

    templateUrl: './trips.html',
    styleUrl: './trips.scss',
})

export class Trips {

  private readonly tripsService = inject(TripsService);

  readonly trips = signal(this.tripsService.trips);
}
