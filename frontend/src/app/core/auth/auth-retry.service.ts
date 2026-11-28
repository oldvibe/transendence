import { Injectable, inject, Signal, signal } from '@angular/core';
import { skip, take } from 'rxjs';
import { AuthService } from './auth.service';

export interface AuthRetry {
  readonly retrying: Signal<boolean>;
  readonly retryFailed: Signal<boolean>;
  retry(): void;
}

@Injectable({ providedIn: 'root' })
export class AuthRetryService implements AuthRetry {
  private readonly auth = inject(AuthService);

  readonly retrying = signal(false);
  readonly retryFailed = signal(false);

  retry(): void {
    if (this.retrying() || this.auth.authState() !== 'unverified') {
      return;
    }

    this.retrying.set(true);
    this.retryFailed.set(false);

    this.auth.authState$.pipe(skip(1), take(1)).subscribe((state) => {
      this.retrying.set(false);
      this.retryFailed.set(state === 'unverified');
    });

    this.auth.retryLoad();
  }
}
