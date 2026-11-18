import { Component, input, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { NavLink } from '@/shared/models/nav.types';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  host: {
    '[class.active]': 'isOpen()',
    '(click)':'toggle()'
  },
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, RouterLinkActive, TranslocoDirective],
  standalone: true
})

export class DropdownComponent {
    
    readonly links = input<NavLink[]>([]);
    readonly label = input<string>('');
    protected readonly isOpen = signal(true);

    toggle(): void {
        this.isOpen.set(!this.isOpen());
    }

}

