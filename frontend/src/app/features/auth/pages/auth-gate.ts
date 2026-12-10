import { Component, inject, computed } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { AlreadySignedIn } from './already-signed-in';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-auth-gate',
  imports: [AlreadySignedIn, TranslocoDirective],
  template: `
    @if (isAuthenticated()) {
      <app-already-signed-in />
    } @else if (isInitializing()) {
      <div *transloco="let t" class="flex flex-col gap-5" role="status" aria-busy="true">
        <span class="sr-only">{{ t('sessionCheck.loadingSession') }}</span>
        <div class="flex flex-col gap-3">
          <span class="h-3 w-24 animate-pulse rounded-sm bg-surface-container-high motion-reduce:animate-none"></span>
          <span class="h-9 w-3/4 animate-pulse rounded-md bg-surface-container-high motion-reduce:animate-none"></span>
          <span class="h-4 w-full animate-pulse rounded-sm bg-surface-container-high motion-reduce:animate-none"></span>
        </div>
        <span class="h-12 w-full animate-pulse rounded-md bg-surface-container-high motion-reduce:animate-none"></span>
        <span class="h-12 w-full animate-pulse rounded-md bg-surface-container-high motion-reduce:animate-none"></span>
        <span class="h-12 w-full animate-pulse rounded-md bg-surface-container-high motion-reduce:animate-none"></span>
      </div>
    } @else {
      <ng-content />
    }
  `,
})
export class AuthGate {
  private readonly auth = inject(AuthService);
  protected readonly isAuthenticated = computed(() => this.auth.authState() === 'authenticated');
  protected readonly isInitializing = computed(() => this.auth.authState() === 'initializing');
}
