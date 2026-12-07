import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-transport',
  imports: [TranslocoDirective],
  templateUrl: './transport.html',
  styleUrl: './transport.scss',
})
export class Transport {}
