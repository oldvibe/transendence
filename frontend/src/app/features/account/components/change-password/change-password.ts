import { FormControl, FormGroup, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { ChangeDetectorRef, Component, inject, output } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';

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
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private _state: ChangePasswordFormState = 'idle';

  get state(): ChangePasswordFormState {
    return this._state;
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
    this._state = 'submitting';
  }

  clearFeedback() {
    this.fieldErrors.currentPassword = null;
    this.fieldErrors.newPassword = null;
    this.fieldErrors.confirmPassword = null;
  }
}