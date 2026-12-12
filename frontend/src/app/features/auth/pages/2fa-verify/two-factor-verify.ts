
import { Component } from '@angular/core'
import { inject } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';

@Component({
  selector: 'app-two-factor-verify',
  templateUrl: './two-factor-verify.html',
  styleUrl: './two-factor-verify.scss',
})

export class TwoFactorVerify {
  // This component is a placeholder for the two-factor authentication verification page.
  // You can implement the necessary logic and UI for verifying the two-factor authentication code here.
  private readonly auth = inject(AuthService);
  private readonly navigation = inject(NavigationService);
}
