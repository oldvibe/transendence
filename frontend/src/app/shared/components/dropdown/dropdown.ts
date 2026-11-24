import { Component, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavLink } from '@/shared/models/nav.types';
import { Backdrop } from '../backdrop/backdrop';
import { BackdropContent } from '../backdrop/backdrop-content';

@Component({
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, TranslocoDirective, Backdrop],
  standalone: true
})

export class Dropdown implements BackdropContent {
  readonly links = input<NavLink[]>([]);

  readonly target = input<string>('');

  readonly isOpen = signal(false);

  toggle(): void {
    console.log('toggle called');
    this.isOpen.set(!this.isOpen());
  }

  close(event: MouseEvent): void {
    if (event.target === event.currentTarget) {
      this.isOpen.set(false);
    }
  }
}

