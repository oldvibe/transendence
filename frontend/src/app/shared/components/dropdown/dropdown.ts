import { Component, Host, HostListener, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavLink } from '@/shared/models/nav.types';


@Component({
  host: {
    '[class.active]': 'isOpen()',
  },
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, TranslocoDirective],
  standalone: true
})

export class DropdownComponent  {
  readonly links = input<NavLink[]>([]);
  readonly label = input<string>('');
  protected readonly isOpen = signal(false);

  toggle(): void {
    console.log('toggle???\n');
    this.isOpen.set(!this.isOpen());
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (!target.closest('.dropdown-trigger') && !target.closest('.dropdown-target')) {
      this.isOpen.set(false);
    }
  } 
}
