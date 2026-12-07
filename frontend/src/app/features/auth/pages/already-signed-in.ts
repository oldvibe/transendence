import { Component, inject, computed } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '@/core/auth/auth.service';
import { RETURN_URL_PARAM } from '@/core/utils/url.utils';
import { NavigationService } from '@/core/services/navigation.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-already-signed-in',
  imports: [TranslocoDirective],
  template: `
    <section *transloco="let t" class="text-left max-lg:text-center" role="status" aria-live="polite">
      <h1 class="font-[var(--atlas-display-font)] text-3xl leading-tight text-[var(--atlas-text)] sm:text-4xl">{{ name() ? t('sessionCheck.alreadySignedInAs', { name: name() }) : t('sessionCheck.alreadySignedIn') }}</h1>
      <button
        class="mt-8 inline-flex min-h-12 min-w-32 items-center justify-center rounded-md bg-[var(--atlas-button-bg)] px-5 py-3 text-sm font-bold text-[var(--atlas-button-text)] transition hover:-translate-y-0.5 hover:brightness-105 max-lg:mx-auto"
        type="button"
        (click)="continue()"
      >
        {{ t('sessionCheck.continue') }}
      </button>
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
