import { FormControl, FormGroup, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { ChangeDetectorRef, Component, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages, translateServerErrorMessage } from '@/shared/forms/form-error-messages';
import { ChangePasswordRequest } from '@/core/auth/auth.models';
import { readBackendError } from '@/core/auth/auth.utils';
import { AuthService } from '@/core/auth/auth.service';
import { NotificationService } from '@/core/services/notification.service';

type ChangePasswordFormState = 'idle' | 'submitting' | 'success' | 'error';

const passwordsMatch: ValidatorFn = (control) => {
  const newPassword = control.get('newPassword')?.value;
  const confirmPassword = control.get('confirmPassword')?.value;

  return typeof confirmPassword === 'string'
    && confirmPassword.trim() !== ''
    && newPassword !== confirmPassword
    ? { passwordMismatch: true }
    : null;
};

@Component({
  selector: 'app-change-password',
  templateUrl: './change-password.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    TextFieldComponent,
    ErrorMessage
  ]
})
export class ChangePasswordForm {
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly _state = signal<ChangePasswordFormState>('idle');

  get state(): ChangePasswordFormState {
    return this._state();
  }

  readonly cancel = output<void>();
  currentPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.currentPassword);
  newPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.newPassword);
  confirmPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.confirmPassword);
  readonly passwordMismatchError = FORM_ERROR_MESSAGE_KEYS.changePassword.confirmPassword.passwordMismatch;

  readonly form = new FormGroup({
    currentPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    }),
    newPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), notBlank]
    }),
    confirmPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    })
  }, { validators: passwordsMatch });

  serverError = signal<string | null>(null);
  fieldErrors = {
    currentPassword: null as string | null,
    newPassword: null as string | null,
    confirmPassword: null as string | null
  };

  constructor() {
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  private refreshTranslatedFieldErrors() {
    this.currentPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.currentPassword);
    this.newPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.newPassword);
    this.confirmPasswordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changePassword.confirmPassword);

    if (this.form.controls.currentPassword.invalid && this.fieldErrors.currentPassword !== null) {
      this.fieldErrors.currentPassword = getFormErrorMessage(this.form.controls.currentPassword, this.currentPasswordErrorMessages);
    }
    if (this.form.controls.newPassword.invalid && this.fieldErrors.newPassword !== null) {
      this.fieldErrors.newPassword = getFormErrorMessage(this.form.controls.newPassword, this.newPasswordErrorMessages);
    }
    if (this.form.controls.confirmPassword.invalid && this.fieldErrors.confirmPassword !== null) {
      this.fieldErrors.confirmPassword = getFormErrorMessage(this.form.controls.confirmPassword, this.confirmPasswordErrorMessages)
        ?? (this.form.hasError('passwordMismatch') && this.form.controls.confirmPassword.touched
          ? this.passwordMismatchError
          : null);
    }
    this.changeDetector.markForCheck();
  }

  updateFieldErrors() {
    this.fieldErrors.currentPassword = getFormErrorMessage(this.form.controls.currentPassword, this.currentPasswordErrorMessages);
    this.fieldErrors.newPassword = getFormErrorMessage(this.form.controls.newPassword, this.newPasswordErrorMessages);
    this.fieldErrors.confirmPassword = getFormErrorMessage(this.form.controls.confirmPassword, this.confirmPasswordErrorMessages)
      ?? (this.form.hasError('passwordMismatch') && this.form.controls.confirmPassword.touched
        ? this.passwordMismatchError
        : null);
  }

  changePassword() {
    this._state.set('submitting');
    this.clearFeedback();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this._state.set('error');
      return;
    }

    this.form.disable({ emitEvent: false });
    const formValue = this.form.getRawValue();
    const request: ChangePasswordRequest = {
      currentPassword: formValue.currentPassword,
      newPassword: formValue.newPassword
    };

    this.auth.changePassword(request)
    .subscribe({
      next: () => {
        this._state.set('success');
        this.form.enable({ emitEvent: false });
        this.notification.success(this.transloco.translate('changePassword.successMessage'));
        this.cancel.emit();
      },
      error: (err) => {
        this._state.set('error');
        const error = readBackendError(err);
        if (error) {
          this.serverError.set(translateServerErrorMessage(error.code, this.transloco));
          this.form.enable({ emitEvent: false });
        } else {
          this.serverError.set(this.transloco.translate('changePassword.unknownError'));
          this.form.enable({ emitEvent: false });
        }
      }
    });
  }

  clearFeedback() {
    this.serverError.set(null);
    this.fieldErrors.currentPassword = null;
    this.fieldErrors.newPassword = null;
    this.fieldErrors.confirmPassword = null;
  }
}