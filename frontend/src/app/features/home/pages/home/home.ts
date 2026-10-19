import { Component } from '@angular/core';

@Component({
  selector: 'app-home',
  imports: [],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})

export class Home {
  isLoading = true;
  cities = ['Marrakesh', 'Casablanca', 'Rabat', 'Agadir'];
}

