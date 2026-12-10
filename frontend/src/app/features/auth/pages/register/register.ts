import { AuthService } from '@/core/auth/auth.service';
import { isTokenResponse, RegisterRequest, ErrorResponse } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank } from '@/shared/validators/form.validators';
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
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';
import { LEGAL_DOCUMENT_METADATA } from '@/features/legal/legal-document/legal-document.metadata';
import { GoogleAuthButton } from '../../components/google-auth-button/google-auth-button';
import { ErrorMessage } from '@/shared/components/error-message/error-message';

type RegisterState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

@Component({
    selector: 'app-register',
    imports: [ReactiveFormsModule, RouterLink, TranslocoDirective, MatIconModule, TextFieldComponent, GoogleAuthButton, ErrorMessage],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})

export class Register {
  state: RegisterState = 'idle';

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

  serverError = signal<{ code: string; message: string } | null>(null);

  fieldErrors = {
    username: null as string | null,
    email: null as string | null,
    password: null as string | null,
    termsAccepted: null as string | null
  };

  form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(3), notBlank]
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
    if (this.form.controls.termsAccepted.invalid && this.fieldErrors.termsAccepted !== null) {
      this.fieldErrors.termsAccepted = getFormErrorMessage(this.form.controls.termsAccepted, this.termsErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

  termsInvalid(): boolean {
    const control = this.form.controls.termsAccepted;
    return control.invalid && (control.touched || control.dirty);
  }

  termsError(): string | null {
    return getFormErrorMessage(this.form.controls.termsAccepted, this.termsErrorMessages);
  }

  updateFieldErrors() {
    this.fieldErrors.username = getFormErrorMessage(this.form.controls.displayName, this.usernameErrorMessages);
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
    this.fieldErrors.termsAccepted = getFormErrorMessage(this.form.controls.termsAccepted, this.termsErrorMessages);
  }

  updateServerFieldErrors(fieldErrors: Record<string, string>) {
    for (const field in fieldErrors) {
      if (field === 'displayName' || field === 'username') {
          this.fieldErrors.username = fieldErrors[field];
      } else if (field === 'email') {
          this.fieldErrors.email = fieldErrors[field];
      } else if (field === 'password') {
          this.fieldErrors.password = fieldErrors[field];
      } else if (field === 'termsAccepted') {
          this.fieldErrors.termsAccepted = fieldErrors[field];
      }
    }
  }

  clearServerFeedback(field: 'username' | 'email' | 'password' | 'termsAccepted') {
    this.serverError.set(null);
    this.fieldErrors[field] = null;
  }

  register() {
      this.state = 'submitting';
      this.serverError.set(null);
      this.clearServerFieldErrors();
      if (this.form.invalid) {
          this.form.markAllAsTouched();
          this.updateFieldErrors();
          this.state = 'error';
          return;
      }

      this.setFormBusy(true);

      const request = this.form.getRawValue() as RegisterRequest;
      this.authService.register(request).subscribe({
          next: (_) => {
              this.setFormBusy(false);
              this.state = 'success';
              this.navigation.goToLoginWithEmail(this.form.controls.email.value);
              this.notificationService.success(this.transloco.translate('notifications.registrationSuccess'));
          },
          error: (error: HttpErrorResponse) => {
              this.setFormBusy(false);
              this.state = 'error';

              const backendError = this.readBackendError(error);

              console.log('Backend error:', backendError);

              // GlobalExceptionHandler uses fieldErrors for bean validation, so map backend names to UI names.
              if (backendError?.code === 'VALIDATION_ERROR' && backendError.fieldErrors) {
                  this.updateServerFieldErrors(backendError.fieldErrors);
                  return;
              }
              if (backendError?.status == 401 && backendError?.code === 'UNAUTHORIZED') {
                  this.serverError.set({
                      code: backendError.code,
                      message: backendError.message || this.transloco.translate('notifications.unauthorized')
                  });
                  console.log('Unauthorized error:', this.serverError());
                  return;
              }
              // AuthService maps duplicate emails to HTTP 409 with the stable CONFLICT code.
              if (backendError?.code === 'CONFLICT' || error.status === 409) {
                  this.serverError.set({
                      code: backendError?.code || 'CONFLICT',
                      message: backendError?.message || this.transloco.translate('notifications.emailExists')
                  });
                  console.log('Conflict error:', this.serverError());
                  return;
              }

              // Security failures can currently bypass the canonical envelope, so keep a safe fallback.
              this.serverError.set({
                  code: backendError?.code || 'UNKNOWN_ERROR',
                  message: backendError?.message || this.transloco.translate('notifications.registrationFailed'),
              });
              console.log('Unknown error:', this.serverError());
          }
      });
  }

  registerWithGoogle(idToken: string) {
    console.log('Received Google ID token:', idToken);
      if (
          !this.form.controls.termsAccepted.value
          || this.state === 'submitting'
          || this.state === 'loading'
      ) {
          return;
      }

      this.state = 'submitting';
      this.serverError.set(null);
      this.setFormBusy(true);
      this.authService.googleLogin({ idToken }).subscribe({
        next: (response) => {
              if (!isTokenResponse(response)) {
                  this.setFormBusy(false);
                  this.state = 'error';
                  this.serverError.set({
                      code: 'TWO_FACTOR_REQUIRED',
                      message: this.transloco.translate('auth.google.twoFactorPending'),
                  });
                  return;
              }

              this.state = 'loading';
              this.authService.getUser().subscribe({
                  next: (user) => {
                      this.authService.setCurrentUser(user);
                      this.state = 'success';
                      console.log('User registered and logged in with Google:', user);
                      this.notificationService.success(this.transloco.translate('notifications.registrationSuccess'));
                      void this.navigation.goto(this.navigation.readReturnUrl());
                  },
                  error: (error: HttpErrorResponse) => {
                      this.setFormBusy(false);
                      this.state = 'error';
                      const backendError = this.readBackendError(error);
                      console.error('Error fetching user after Google login:', backendError);
                      this.serverError.set({
                          code: backendError?.code || 'UNKNOWN_ERROR',
                          message: backendError?.message || this.transloco.translate('notifications.registrationFailed'),
                      });
                  }
              });
          },
          error: (error: HttpErrorResponse) => {
              this.setFormBusy(false);
              this.state = 'error';
              const backendError = this.readBackendError(error);
              console.error('Error during Google login:', backendError);
              this.serverError.set({
                  code: backendError?.code || 'UNKNOWN_ERROR',
                  message: backendError?.message || this.transloco.translate('auth.google.signUpError'),
              });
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
    this.fieldErrors.termsAccepted = null;
  }

  private readBackendError(error: HttpErrorResponse): ErrorResponse | null {
    const body = error.error;
    if (body && typeof body === 'object' && typeof body.message === 'string') {
        return body as ErrorResponse;
    }
    return null;
  }
}
