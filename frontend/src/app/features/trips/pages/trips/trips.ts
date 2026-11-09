import { Component } from '@angular/core';

@Component({
    selector: 'app-trips',

    templateUrl: './trips.html',
    styleUrl: './trips.scss',
})

export class Trips {
    trips: string[] = ['Trip 1', 'Trip 2', 'Trip 3', 'Trip 4', 'Trip 5', 'Trip 6', 'Trip 7', 'Trip 8', 'Trip 9', 'Trip 10'];
    
}
