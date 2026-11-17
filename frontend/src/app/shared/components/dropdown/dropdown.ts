import { Component, input, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { NavLink } from '@/shared/models/nav.types';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, RouterLinkActive, TranslocoDirective],
})

export class DropdownComponent {
    
    readonly links = input<NavLink[]>([]);
    
    protected readonly isOpen = signal(false);

    toggle(): void {
        this.isOpen.set(!this.isOpen());
    }

}

