import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Backdrop } from '@/shared/components/backdrop/backdrop';

@Component({
  selector: 'app-home',
  imports: [/*CityCard, MatchCard,*/ TranslocoDirective, Backdrop],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  isLoading = true;
  theme = 'dark';
}
