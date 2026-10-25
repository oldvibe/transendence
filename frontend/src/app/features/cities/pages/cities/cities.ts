import { Component } from '@angular/core';

@Component({
  selector: 'app-cities',
  templateUrl: './cities.html',
  styleUrl: './cities.scss',
})

export class Cities {
    cities: string[] = ['Rabat', 'Casablanca', 'Marrakech', 'Fes', 'Tangier', 'Agadir', 'Ouarzazate', 'Essaouira', 'Chefchaouen', 'Ifrane'];
}