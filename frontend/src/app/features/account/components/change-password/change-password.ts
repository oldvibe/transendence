import { FormControl, FormGroup, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { Component, output } from '@angular/core';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective } from '@jsverse/transloco';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS } from '@/shared/forms/form-error-messages';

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
    TextFieldComponent
  ]
})
export class ChangePasswordForm {
  private _state: ChangePasswordFormState = 'idle';

  get state(): ChangePasswordFormState {
    return this._state;
  }

  readonly cancel = output<void>();
  readonly currentPasswordErrorMessages = FORM_ERROR_MESSAGE_KEYS.changePassword.currentPassword;
  readonly newPasswordErrorMessages = FORM_ERROR_MESSAGE_KEYS.changePassword.newPassword;
  readonly confirmPasswordErrorMessages = FORM_ERROR_MESSAGE_KEYS.changePassword.confirmPassword;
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

  fieldErrors = {
    currentPassword: null as string | null,
    newPassword: null as string | null,
    confirmPassword: null as string | null
  };

  updateFieldErrors() {
    this.fieldErrors.currentPassword = getFormErrorMessage(this.form.controls.currentPassword, this.currentPasswordErrorMessages);
    this.fieldErrors.newPassword = getFormErrorMessage(this.form.controls.newPassword, this.newPasswordErrorMessages);
    this.fieldErrors.confirmPassword = getFormErrorMessage(this.form.controls.confirmPassword, this.confirmPasswordErrorMessages)
      ?? (this.form.hasError('passwordMismatch') && this.form.controls.confirmPassword.touched
        ? this.passwordMismatchError
        : null);
  }

  changePassword() {
    this._state = 'submitting';
  }

  clearFeedback() {
    this.fieldErrors.currentPassword = null;
    this.fieldErrors.newPassword = null;
    this.fieldErrors.confirmPassword = null;
  }
}