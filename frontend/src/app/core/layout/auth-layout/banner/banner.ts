import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AuthService } from '@/core/auth/auth.service';


@Component({
  selector: 'app-banner',
  templateUrl: './banner.html',
    styleUrl: './banner.scss'
})
export class AuthBannerComponent {
  private readonly auth = inject(AuthService);
  readonly authState = toSignal(this.auth.authState$, { requireSync: true });

  retry(): void {
    this.auth.init();
  }
}