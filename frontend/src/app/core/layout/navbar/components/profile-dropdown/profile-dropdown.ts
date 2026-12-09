import { Component, input, output } from '@angular/core';
import { RouterLink, type UrlTree } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import type { User } from '@/core/auth/auth.models';
import { Avatar } from '@/shared/components/avatar/avatar';

@Component({
  selector: 'app-profile-dropdown',
  templateUrl: './profile-dropdown.html',
  styleUrls: ['./profile-dropdown.scss'],
  imports: [Avatar, MatIconModule, RouterLink, TranslocoDirective],
  standalone: true,
})
export class ProfileDropdownComponent {
  readonly user = input.required<User>();
  readonly accountUrl = input.required<UrlTree>();
  readonly tripsUrl = input.required<UrlTree>();
  readonly logout = output<void>();
}
