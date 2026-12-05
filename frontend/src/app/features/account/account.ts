import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError, validUrl, isHttps } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { APP_ROUTES } from '@/app-routes';
import { Modal } from '@/shared/components/modal/modal';
import { FORM_ERROR_MESSAGE_KEYS } from '@/shared/forms/form-error-messages';

import { ChangeEmailForm } from './components/change-email/change-email';
import { ChangePasswordForm } from './components/change-password/change-password';
import { DeleteAccountForm } from './components/delete-account/delete-account';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';
type ActiveModal = 'CHANGE_EMAIL' | 'CHANGE_PASSWORD' | 'DELETE_ACCOUNT' | 'ENABLE_2FA' | 'DISABLE_2FA' | null;

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule,
    TextFieldComponent,
    TranslocoDirective,
    MatIconModule,
    Modal,
    ChangeEmailForm,
    ChangePasswordForm,
    DeleteAccountForm
  ],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})
export class Account implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  readonly modalState = signal<ActiveModal>(null);
  readonly twoFactorSetup = signal<{ secret: string; otpauthUri: string } | null>(null);
  readonly recoveryCodes = signal<string[]>([]);
  readonly twoFactorError = signal<string | null>(null);
  readonly twoFactorSubmitting = signal(false);

  readonly welcome = this.auth.currentUser()?.displayName ? 'Welcome, ' + this.auth.currentUser()?.displayName + '!' : 'Welcome!';

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = FORM_ERROR_MESSAGE_KEYS.account.displayName;
  readonly emailErrorMessages = FORM_ERROR_MESSAGE_KEYS.account.email;
  readonly imageErrorMessages = FORM_ERROR_MESSAGE_KEYS.account.image;

  form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(3), notBlank, notWhitespace]
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, notBlank, notWhitespace]
    }),
    image: new FormControl<string | null>(null, {
      validators: [Validators.maxLength(1024), validUrl, isHttps]
    })
  });

  fieldErrors = {
    displayName: null as string | null,
    email: null as string | null,
    image: null as string | null
  };

  readonly enableTwoFactorForm = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^\d{6}$/)]
    })
  });

  readonly disableTwoFactorForm = new FormGroup({
    currentPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    }),
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^\d{6}$/)]
    })
  });

  ngOnInit() {
    const user = this.auth.currentUser();
    if (user) {
      this.form.patchValue({ displayName: user.displayName, email: user.email, image: user.image });
    }
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, this.imageErrorMessages);
  }

  clearFeedback() {
    this.serverError.set(null);
  }

  hasChanges() {
    const user = this.auth.currentUser();
    const values = this.form.getRawValue();
    const image = values.image?.trim() || '';
    const currentImage = user?.image?.trim() || '';

    return !!user && (
      values.displayName.trim() !== user.displayName
      || values.email.trim() !== user.email
      || image !== currentImage
    );
  }

  updateAccount() {
    if (this._state === 'submitting') {
      return;
    }

    this._state = 'submitting';
    this.clearFeedback();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this._state = 'error';
      return;
    }

    this.form.disable({ emitEvent: false });
    const values = this.form.getRawValue();
    this.auth.patchUser({
      displayName: values.displayName,
      email: values.email,
      image: values.image?.trim() || ''
    }).subscribe({
      next: () => {
        this.auth.loadCurrentUser().subscribe({
          next: () => {
            this._state = 'success';
            this.form.markAsPristine();
            this.notification.success('account.updated');
            this.form.enable({ emitEvent: false });
          },
          error: (error: HttpErrorResponse) => this.handleError(error)
        });
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  private handleError(error: HttpErrorResponse) {
    const backendError = readBackendError(error);
    this._state = 'error';
    this.form.enable({ emitEvent: false });
    this.serverError.set(backendError?.message || 'account.updateFailed');
  }

  deleteAccount() {
    if (this._state === 'submitting') {
      return;
    }
  }

  logout() {
    this.auth.logout();
    void this.navigation.goto(APP_ROUTES.login);
  }

  openModal(modalType: ActiveModal) {
    this.twoFactorError.set(null);
    if (modalType === 'ENABLE_2FA') {
      this.recoveryCodes.set([]);
      this.enableTwoFactorForm.reset();
      this.auth.setupTwoFactor().subscribe({
        next: (setup) => this.twoFactorSetup.set(setup),
        error: (error: HttpErrorResponse) => this.setTwoFactorError(error)
      });
    }
    if (modalType === 'DISABLE_2FA') {
      this.disableTwoFactorForm.reset();
    }
    this.modalState.set(modalType);
  }

  closeModal() {
    this.modalState.set(null);
    this.twoFactorSetup.set(null);
    this.recoveryCodes.set([]);
    this.twoFactorError.set(null);
  }

  enableTwoFactor() {
    if (this.enableTwoFactorForm.invalid || this.twoFactorSubmitting()) {
      this.enableTwoFactorForm.markAllAsTouched();
      return;
    }
    
    this.twoFactorSubmitting.set(true);
    this.twoFactorError.set(null);
    this.auth.enableTwoFactor(this.enableTwoFactorForm.getRawValue()).subscribe({
      next: (response) => {
        this.twoFactorSubmitting.set(false);
        this.recoveryCodes.set(response.recoveryCodes);
        this.twoFactorSetup.set(null);
        this.auth.loadCurrentUser().subscribe({
          next: () => this.notification.success('account.accountSecurity.twoFactor.enabled'),
          error: (error: HttpErrorResponse) => this.setTwoFactorError(error)
        });
      },
      error: (error: HttpErrorResponse) => {
        this.twoFactorSubmitting.set(false);
        this.setTwoFactorError(error);
      }
    });
  }

  disableTwoFactor() {
    if (this.disableTwoFactorForm.invalid || this.twoFactorSubmitting()) {
      this.disableTwoFactorForm.markAllAsTouched();
      return;
    }
    this.twoFactorSubmitting.set(true);
    this.twoFactorError.set(null);
    this.auth.disableTwoFactor(this.disableTwoFactorForm.getRawValue()).subscribe({
      next: () => {
        this.twoFactorSubmitting.set(false);
        this.auth.loadCurrentUser().subscribe({
          next: () => {
            this.notification.success('account.accountSecurity.twoFactor.disabled');
            this.closeModal();
          },
          error: (error: HttpErrorResponse) => this.setTwoFactorError(error)
        });
      },
      error: (error: HttpErrorResponse) => {
        this.twoFactorSubmitting.set(false);
        this.setTwoFactorError(error);
      }
    });
  }

  private setTwoFactorError(error: HttpErrorResponse) {
    const backendError = readBackendError(error);
    this.twoFactorError.set(backendError?.message || 'account.accountSecurity.twoFactor.error');
  }
}
