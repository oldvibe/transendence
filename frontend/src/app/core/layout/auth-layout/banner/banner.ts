import { Component, inject } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';


@Component({
  selector: 'app-banner',
  templateUrl: './banner.html',
    styleUrl: './banner.scss'
})
export class AuthBannerComponent {
  private readonly auth = inject(AuthService);
  readonly authState = this.auth.authState;

  retry(): void {
    this.auth.init();
  }
}