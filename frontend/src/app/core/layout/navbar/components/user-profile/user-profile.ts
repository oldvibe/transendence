import { Component, input, output } from '@angular/core';
import { RouterLink, type UrlTree } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import type { User } from '@/core/auth/auth.models';
import { Avatar } from '@/shared/components/avatar/avatar';

@Component({
  selector: 'app-profile',
  templateUrl: './user-profile.html',
  styleUrl: './user-profile.scss',
  imports: [Avatar, MatIconModule, RouterLink, TranslocoDirective],
  standalone: true
})
export class UserProfile {
  readonly user = input.required<User>();
  readonly accountUrl = input.required<UrlTree>();
  readonly tripsUrl = input.required<UrlTree>();
  readonly logout = output<void>();
}

