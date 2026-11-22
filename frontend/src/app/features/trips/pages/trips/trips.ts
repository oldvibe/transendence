import { Component, inject, signal } from '@angular/core';
import { TripsService } from '../../trips.service';

@Component({
    selector: 'app-trips',

    templateUrl: './trips.html',
    styleUrl: './trips.scss',
})

export class Trips {

  private readonly tripsService = inject(TripsService);

  readonly trips = signal(this.tripsService.trips);
}
