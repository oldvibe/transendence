import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-hotels',
  imports: [TranslocoDirective],
  templateUrl: './hotels.html',
  styleUrl: './hotels.scss',
})
export class Hotels {}
