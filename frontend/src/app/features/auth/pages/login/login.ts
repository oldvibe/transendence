import { AuthService } from '@/core/auth/auth.service';
import { LoginRequest } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { TranslocoService } from '@jsverse/transloco';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { REASONS, RETURN_URL_PARAM, REASON_PARAM } from '@/core/utils/url.utils';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';


type LoginState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, TranslocoDirective, TextFieldComponent],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {

  state: LoginState = 'idle';

  private readonly authService = inject(AuthService);
  private readonly navigation = inject(NavigationService);
  private readonly route = inject(ActivatedRoute);
  private readonly notificationService = inject(NotificationService);
  private readonly transloco = inject(TranslocoService);

  readonly registerUrl = this.navigation.to(APP_ROUTES.register);
  readonly emailErrorMessages = {
    required: this.transloco.translate('auth.login.errors.emailRequired'),
    email: this.transloco.translate('auth.login.errors.emailInvalid')
  };
  readonly passwordErrorMessages = {
    required: this.transloco.translate('auth.login.errors.passwordRequired'),
    notBlank: this.transloco.translate('auth.login.errors.passwordBlank')
  };
  
  form = new FormGroup({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    })
  });

  fieldErrors = {
    email: null as string | null,
    password: null as string | null
  };

  serverError = signal<{ code: string; message: string } | null>(null);
  ngOnInit() {
    const email = history['state']?.email;
    const reason = this.route.snapshot.queryParamMap.get(REASON_PARAM);
    const logoutReason = this.authService.readLogoutReason();
    const returnUrl = this.route.snapshot.queryParamMap.get(RETURN_URL_PARAM);
    console.log(returnUrl, reason);
    console.log(history['state']);
    console.log('Login page initialized with email:', email, 'logoutReason:', logoutReason, 'returnUrl:', returnUrl);
    if (typeof email === 'string') {
      this.form.controls.email.setValue(email);
    }
    // session expired or refresh failed
    if (logoutReason && returnUrl && reason === REASONS.AUTH_REQUIRED) {
      this.notificationService.info(logoutReason);
    } else if (returnUrl && reason === REASONS.AUTH_REQUIRED) {
      // user was redirected to login page by auth guard
      this.notificationService.info(this.transloco.translate('notifications.authRequired'));
      // remove the returnUrl from the query params to avoid showing the message again on page refresh
    }
    this.navigation.removeQureryParam(REASON_PARAM);
  }

  updateFieldErrors() {
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
      required: this.transloco.translate('auth.login.errors.emailRequired'),
      email: this.transloco.translate('auth.login.errors.emailInvalid')
    });

    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, {
      required: this.transloco.translate('auth.login.errors.passwordRequired'),
      notBlank: this.transloco.translate('auth.login.errors.passwordBlank')
    });
  }

  login() {
    this.state = 'submitting';

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this.state = 'error';
      return;
    }

    const request = this.form.getRawValue() as LoginRequest;
    this.authService.login(request).subscribe({
      next: (response) => {
        console.log('Login successful:', response);
        this.authService.getUser().subscribe({
          next: (user) => {
            console.log('Current user loaded:', user);
            this.authService.setCurrentUser(user);
            console.log('Current user set in AuthService:', this.authService.currentUser());
            this.navigation.goto(this.navigation.readReturnUrl());
            this.notificationService.success(this.transloco.translate('notifications.welcomeBack', { name: user.displayName }));
            this.state = 'success';
          },
          error: (error) => {
            this.state = 'error';
            console.error('Failed to load current user:', error);
            const backendError = readBackendError(error);
            this.serverError.set(backendError);
          }
        });
      },
      error: (error) => {
        this.state = 'error';
        console.error('Login failed:', error);
        const backendError = readBackendError(error);
        if (backendError?.code == 'VALIDATION_ERROR' && backendError.fieldErrors) {
          this.updateServerFieldErrors(backendError.fieldErrors);
          return;
		    }
        if (backendError?.code == 'UNAUTHORIZED') {
          this.serverError.set({ code: backendError.code, message: backendError.message || this.transloco.translate('notifications.invalidCredentials') });
          return;
        }

        this.serverError.set({ code: backendError?.code || 'UNKNOWN_ERROR', message: backendError?.message || this.transloco.translate('notifications.unknownError') });
      }
    });
  }

  private updateServerFieldErrors(fieldErrors: Record<string, string>) {
    for (const field in fieldErrors) {
      if (field === 'email') {
        this.fieldErrors.email = fieldErrors[field];
      } else if (field === 'password') {
        this.fieldErrors.password = fieldErrors[field];
      }
    }
  }
}
