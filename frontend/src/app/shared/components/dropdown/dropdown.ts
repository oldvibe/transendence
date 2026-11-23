import { Component, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavLink } from '@/shared/models/nav.types';
import { Backdrop } from '../backdrop/backdrop';

@Component({
  host: {
    '[class.active]': 'isOpen()',
  },
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, TranslocoDirective, Backdrop],
  standalone: true
})

export class Dropdown  {
  readonly links = input<NavLink[]>([]);
  readonly isOpen = signal(false);

  toggle(): void {
    console.log('toggle called');
    this.isOpen.set(!this.isOpen());
  }

  protected close(event: any): void {
    console.log(event)
    this.isOpen.set(false);
  }
 
}

