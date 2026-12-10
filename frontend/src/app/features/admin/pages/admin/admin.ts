import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-admin',
  imports: [TranslocoDirective],
  templateUrl: './admin.html',
  styleUrl: './admin.scss'
})
export class Admin {}
