import { AuthService } from '@/core/auth/auth.service';
import {  RegisterRequest, ErrorResponse, TwoFactorChallengeResponse } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank, trimmedMinLength } from '@/shared/validators/form.validators';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, inject, Component, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { TranslocoService } from '@jsverse/transloco';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { RETURN_URL_PARAM } from '@/core/utils/url.utils';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';
import { GoogleAuthButton } from '../../components/google-auth-button/google-auth-button';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { handleServerError } from '@/shared/errors/server-error-handler';

type RegisterState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

@Component({
    selector: 'app-register',
    imports: [ReactiveFormsModule, RouterLink, TranslocoDirective, MatIconModule, TextFieldComponent, GoogleAuthButton, ErrorMessage],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})

export class Register {

  readonly state = signal<RegisterState>('idle');

  private readonly authService = inject(AuthService);
  private readonly notificationService = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly loginUrl = this.navigation.to(APP_ROUTES.login);

  emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.email);
  usernameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.username);
  passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.password);
  termsErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.terms);

  serverError = signal<string| null>(null);

  fieldErrors = {
    username: null as string | null,
    email: null as string | null,
    password: null as string | null
  };

  form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, trimmedMinLength(3), Validators.maxLength(50), notBlank]
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, notBlank]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), notBlank]
    }),
    termsAccepted: new FormControl(false, {
      nonNullable: true,
      validators: [Validators.requiredTrue]
    })
  });

  constructor() {
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  private refreshTranslatedFieldErrors() {
    this.emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.email);
    this.usernameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.username);
    this.passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.password);
    this.termsErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.register.terms);

    if (this.form.controls.displayName.invalid && this.fieldErrors.username !== null) {
      this.fieldErrors.username = getFormErrorMessage(this.form.controls.displayName, this.usernameErrorMessages);
    }
    if (this.form.controls.email.invalid && this.fieldErrors.email !== null) {
      this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    }
    if (this.form.controls.password.invalid && this.fieldErrors.password !== null) {
      this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

  updateFieldErrors() {
    this.fieldErrors.username = getFormErrorMessage(this.form.controls.displayName, this.usernameErrorMessages);
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
  }

  clearServerFeedback(field: 'username' | 'email' | 'password') {
    this.serverError.set(null);
    this.fieldErrors[field] = null;
  }

  register() {
    this.state.set('submitting');
    this.state.set('submitting');
    this.serverError.set(null);
    this.clearServerFieldErrors();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this.state.set('error');
      this.state.set('error');
      return;
    }

    this.setFormBusy(true);
    const request = this.form.getRawValue() as RegisterRequest;
    this.authService.register(request).subscribe({
      next: () => {
        this.state.set('success');
        this.state.set('success');
        this.setFormBusy(false);
        this.navigation.goToLoginWithEmail(this.form.controls.email.value);
        this.notificationService.success(this.transloco.translate('notifications.registrationSuccess'));
      },
      error: (error: HttpErrorResponse) => {
        this.setFormBusy(false);
        this.state.set('error');
        this.state.set('error');
        this.serverError.set(handleServerError(error, this.transloco));
        }
    });
  }

  registerWithGoogle(idToken: string) {
    if (this.state() === 'submitting' || this.state() === 'loading') {
    if (this.state() === 'submitting' || this.state() === 'loading') {
      return;
    }

    if (!this.form.controls.termsAccepted.value) {
      this.serverError.set(null);
      this.form.controls.termsAccepted.markAsTouched();
      return;
    }

    this.state.set('submitting');
    this.state.set('submitting');
    this.serverError.set(null);
    this.setFormBusy(true);
    this.authService.googleLogin({ idToken }).subscribe({
      next: (response) => {
        if ((response as TwoFactorChallengeResponse).twoFactorRequired) {
          void this.navigation.goto(APP_ROUTES.twoFactorVerify, {
            [RETURN_URL_PARAM]: this.navigation.readReturnUrl(),
          });
          return;
        }

        this.state.set('loading');
        this.state.set('loading');
        this.authService.getUser().subscribe({
          next: (user) => {
            this.authService.setCurrentUser(user);
            this.state.set('success');
            this.state.set('success');
            this.notificationService.success(this.transloco.translate('notifications.welcome', { name: user.displayName }));
            void this.navigation.goto(this.navigation.readReturnUrl());
          },
          error: (error: HttpErrorResponse) => {
            this.setFormBusy(false);
            this.state.set('error');
            this.state.set('error');
            this.serverError.set(handleServerError(error, this.transloco));
          }
        });
        },
        error: (error: HttpErrorResponse) => {
          this.setFormBusy(false);
          this.state.set('error');
          this.state.set('error');
          this.serverError.set(handleServerError(error, this.transloco));
        }
    });
  }

  private setFormBusy(isBusy: boolean) {
    if (isBusy) {
      this.form.disable({ emitEvent: false });
    } else {
      this.form.enable({ emitEvent: false });
    }
  }

  private clearServerFieldErrors() {
    this.fieldErrors.username = null;
    this.fieldErrors.email = null;
    this.fieldErrors.password = null;
  }
}
