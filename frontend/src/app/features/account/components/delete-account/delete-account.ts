import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages, translateServerErrorMessage } from '@/shared/forms/form-error-messages';
import { AuthService } from '@/core/auth/auth.service';
import { NotificationService } from '@/core/services/notification.service';
import { DeleteUserRequest } from '@/core/auth/auth.models';
import { readBackendError } from '@/core/auth/auth.utils';
import { NavigationService } from '@/core/services/navigation.service';


type DeleteAccountFormState = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-delete-account',
  templateUrl: './delete-account.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    TextFieldComponent,
    ErrorMessage
  ]
})
export class DeleteAccountForm {
  private readonly transloco = inject(TranslocoService);
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly navigation = inject(NavigationService);

  private readonly _state = signal<DeleteAccountFormState>('idle');
  serverError = signal<string | null>(null);

  get state(): DeleteAccountFormState {
    return this._state();
  }

  /** A Google-only account has no password to confirm with. */
  readonly hasPassword = this.auth.currentUser()?.hasPassword ?? true;
  readonly cancel = output<void>();
  passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.deleteAccount.password);
  readonly form = new FormGroup({
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    })
  });

  fieldErrors = {
    password: null as string | null
  };

  constructor() {
    if (!this.hasPassword) {
      this.form.controls.password.clearValidators();
      this.form.controls.password.updateValueAndValidity();
    }
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  private refreshTranslatedFieldErrors() {
    this.passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.deleteAccount.password);

    if (this.form.controls.password.invalid && this.fieldErrors.password !== null) {
      this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

  updateFieldErrors() {
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
  }

  clearFeedback() {
    this.serverError.set(null);
    this.fieldErrors.password = null;
  }

  deleteAccount() {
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
    const request: DeleteUserRequest = {
      password: formValue.password
    };

    this.auth.deleteUser(request).subscribe({
      next: () => {
        this._state.set('success');
        this.auth.setCurrentUser(null);
        this.navigation.goHome();
        this.notification.success(this.transloco.translate('auth.deleteAccount.successMessage'));
      },
      error: (error: HttpErrorResponse) => {
        this._state.set('error');
        const code = readBackendError(error)?.code ?? 'UNKNOWN_ERROR';
        this.serverError.set(translateServerErrorMessage(code, this.transloco));
        this.form.enable({ emitEvent: false });
      }
    });
  }
}