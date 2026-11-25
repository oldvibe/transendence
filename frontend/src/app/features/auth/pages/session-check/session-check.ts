import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from "@/core/auth/auth.service";
import { AuthRetryService } from '@/core/auth/auth-retry.service';
import { RETURN_URL_PARAM } from '@/core/utils/url.utils';
import { safeReturnUrl } from '@/core/utils/url.utils';
import { NavigationService } from '@/core/services/navigation.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-session-check',
  imports: [TranslocoDirective],
  templateUrl: './session-check.html',
})
export class SessionCheck {
  private readonly auth = inject(AuthService);
  private readonly navigation = inject(NavigationService);
  private readonly route = inject(ActivatedRoute);
  readonly authRetry = inject(AuthRetryService);

  readonly authState = this.auth.authState;

  private readonly returnUrl = computed(() => {
    const raw = this.route.snapshot.queryParamMap.get(RETURN_URL_PARAM);
    return safeReturnUrl(raw);
  });

  continue(): void {
    this.navigation.continueTo(this.returnUrl());
  }

  signIn(): void {
    this.navigation.goToLogin({ returnUrl: this.returnUrl(), reason: 'SESSION_CHECK' });
  }
}
