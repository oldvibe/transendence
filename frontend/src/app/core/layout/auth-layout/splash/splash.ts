import { Component, inject } from '@angular/core';
import  { AuthService } from '@/core/auth/auth.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-splash',
  imports: [TranslocoDirective],
  templateUrl: './splash.html',
  styleUrls: ['./splash.scss'],
})
export class SplashComponent {

  readonly auth = inject(AuthService);
  readonly authState = this.auth.authState;
}