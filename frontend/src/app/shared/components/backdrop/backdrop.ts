
import { Component } from '@angular/core';


@Component({
  selector: 'app-backdrop',
  template: `<ng-content />`,
  styleUrl: './backdrop.scss',
  standalone: true
})

export class Backdrop {}