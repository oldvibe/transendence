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
    <section
      *transloco="let t"
      class="flex w-full flex-col gap-5 rounded-xl border border-outline-variant bg-surface-container-lowest p-8"
      role="status"
      aria-live="polite"
    >
      <div class="flex items-center gap-3">
        <span class="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-primary-container text-on-primary-container">
          <span class="material-symbols-outlined text-[24px]" aria-hidden="true">check_circle</span>
        </span>
        <h1 class="am-headline-sm m-0">
          {{ name() ? t('sessionCheck.alreadySignedInAs', { name: name() }) : t('sessionCheck.alreadySignedIn') }}
        </h1>
      </div>

      <p class="am-body-md m-0 text-on-surface-variant">{{ t('sessionCheck.alreadySignedInDescription') }}</p>

      <button type="button" class="am-btn am-btn-primary am-btn-md w-full" (click)="continue()">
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
