import { Component, inject, computed } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { AlreadySignedIn } from './already-signed-in';

@Component({
  selector: 'app-auth-gate',
  imports: [AlreadySignedIn],
  template: `
    @if (isAuthenticated()) {
      <app-already-signed-in />
    } @else {
      <ng-content />
    }
  `,
})
export class AuthGate {
  private readonly auth = inject(AuthService);
  protected readonly isAuthenticated = computed(() => this.auth.authState() === 'authenticated');
}
