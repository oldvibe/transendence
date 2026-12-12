import { AuthService } from '@/core/auth/auth.service';
import { AuthResponse, LoginRequest, TwoFactorChallengeResponse } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ChangeDetectorRef, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { TranslocoService } from '@jsverse/transloco';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { REASONS, RETURN_URL_PARAM, REASON_PARAM } from '@/core/utils/url.utils';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages, translateServerErrorMessage } from '@/shared/forms/form-error-messages';
import { GoogleAuthButton } from '../../components/google-auth-button/google-auth-button';
import { ErrorMessage } from '@/shared/components/error-message/error-message';


type LoginState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, TranslocoDirective, TextFieldComponent, GoogleAuthButton, ErrorMessage],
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
  private readonly changeDetector = inject(ChangeDetectorRef);
  emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.login.email);
  passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.login.password);
  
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

  constructor() {
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  private refreshTranslatedFieldErrors() {
    this.emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.login.email);
    this.passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.login.password);

    if (this.form.controls.email.invalid && this.fieldErrors.email !== null) {
      this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    }
    if (this.form.controls.password.invalid && this.fieldErrors.password !== null) {
      this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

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
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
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
      next: (response) => this.completeAuthentication(response),
      error: (error) => {
        this.state = 'error';
        const backendError = readBackendError(error);
        console.log('Login error:', backendError);
        if (backendError?.code == 'VALIDATION_ERROR' && backendError.fieldErrors) {
          this.updateServerFieldErrors(backendError.fieldErrors);
          return;
		    }

        if (backendError?.status == 400 || backendError?.status == 401) {
          this.serverError.set({
            code: backendError.code,
            message: translateServerErrorMessage(backendError.code, this.transloco)
          });
          return;
        }

        this.serverError.set({
          code: backendError?.code || 'UNKNOWN_ERROR',
          message: translateServerErrorMessage(backendError?.code || 'UNKNOWN_ERROR', this.transloco)
        });
      }
    });
  }

  googleLogin(idToken: string) {
    if (this.state === 'submitting' || this.state === 'loading') {
      return;
    }
    this.state = 'submitting';
    this.serverError.set(null);
    this.authService.googleLogin({ idToken }).subscribe({
      next: (response) => this.completeAuthentication(response),
      error: (error) => {
        this.state = 'error';
        const backendError = readBackendError(error);
        this.serverError.set({
          code: backendError?.code || 'UNKNOWN_ERROR',
          message: translateServerErrorMessage(backendError?.code || 'UNKNOWN_ERROR', this.transloco)
        });
      }
    });
  }

  private completeAuthentication(response: AuthResponse) {
    console.log('Authentication response:', response);
    // 

    if ((response as TwoFactorChallengeResponse).twoFactorRequired) {
      // Handle two-factor authentication
      console.log('Two-factor authentication required. Redirecting to 2FA page.');
      this.navigation.goto(APP_ROUTES.twoFactorVerify, {
        queryParams: {
          [RETURN_URL_PARAM]: this.navigation.readReturnUrl(),
          [REASON_PARAM]: REASONS.AUTH_REQUIRED,
          twoFactorToken: (response as TwoFactorChallengeResponse).twoFactorToken
        }
      });
      return;
    }

    // if (!isTokenResponse(response)) {
    //   this.state = 'error';
    //   this.serverError.set({
    //     code: 'TWO_FACTOR_REQUIRED',
    //     message: translateServerErrorMessage('TWO_FACTOR_REQUIRED', this.transloco),
    //   });
    //   return;
    // }

    this.authService.getUser().subscribe({
      next: (user) => {
        this.authService.setCurrentUser(user);
        void this.navigation.goto(this.navigation.readReturnUrl());
        this.notificationService.success(this.transloco.translate('notifications.welcomeBack', { name: user.displayName }));
        this.state = 'success';
      },
      error: (error) => {
        this.state = 'error';
        const backendError = readBackendError(error);
        this.serverError.set({
          code: backendError?.code || 'UNKNOWN_ERROR',
          message: translateServerErrorMessage(backendError?.code || 'UNKNOWN_ERROR', this.transloco)
        });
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
