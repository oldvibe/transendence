import { Component, input } from '@angular/core';

import { CityDetail as Detail } from '@/features/cities/city.model';

@Component({
    selector: 'app-city-detail',
    templateUrl: './city-detail.html',
    styleUrl: './city-detail.scss',
})

export class CityDetail {
 
    cityDetail = input<Detail | null>(null);


}