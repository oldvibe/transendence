import { Component, inject, computed } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '@/core/auth/auth.service';
import { RETURN_URL_PARAM } from '@/core/utils/url.utils';
import { NavigationService } from '@/core/services/navigation.service';

@Component({
  selector: 'app-already-signed-in',
  template: `
    <section role="status" aria-live="polite">
      <p>You're already signed in{{ name() ? ' as ' + name() : '' }}.</p>
      <button (click)="continue()">Continue</button>
    </section>
  `,
})
export class AlreadySignedIn {
  private readonly auth = inject(AuthService);
  private readonly navigation = inject(NavigationService);
  private readonly route = inject(ActivatedRoute);

  protected readonly name = computed(() => this.auth.currentUser()?.displayName);

  protected continue(): void {
    const raw = this.route.snapshot.queryParamMap.get(RETURN_URL_PARAM);
    this.navigation.continueTo(raw ?? '/');
  }
}
