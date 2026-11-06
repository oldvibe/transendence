import { Component, inject } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { AuthRetryService } from '@/core/auth/auth-retry.service';


@Component({
  selector: 'app-banner',
  templateUrl: './banner.html',
    styleUrl: './banner.scss'
})
export class AuthBannerComponent {
  private readonly auth = inject(AuthService);
  readonly authRetry = inject(AuthRetryService);
  readonly authState = this.auth.authState;
}