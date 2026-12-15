
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '@/core/auth/auth.service';
import { ChangeDetectorRef, Component, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages, translateServerErrorMessage } from '@/shared/forms/form-error-messages';
import { ChangeEmailRequest } from '@/core/auth/auth.models';
import { NotificationService } from '@/core/services/notification.service';
import { HttpErrorResponse } from '@angular/common/http';
import { readBackendError } from '@/core/auth/auth.utils';

type ChangeEmailFormState = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-change-email',
  templateUrl: './change-email.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    TextFieldComponent,
    ErrorMessage
  ]
})
export class ChangeEmailForm {
  private readonly auth = inject(AuthService);
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly notification = inject(NotificationService);
  readonly cancel = output<void>();
  private readonly _state = signal<ChangeEmailFormState>('idle');

  get state(): ChangeEmailFormState {
    return this._state();
  }

  serverError = signal<string | null>(null);
  emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changeEmail.email);
  passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changeEmail.password);
  readonly form = new FormGroup({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, notBlank]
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

  constructor() {
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  private refreshTranslatedFieldErrors() {
    this.emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changeEmail.email);
    this.passwordErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.changeEmail.password);

    if (this.form.controls.email.invalid && this.fieldErrors.email !== null) {
      this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    }
    if (this.form.controls.password.invalid && this.fieldErrors.password !== null) {
      this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

  updateFieldErrors() {
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
  }

  changeEmail() {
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
    const request: ChangeEmailRequest = {
      email: formValue.email.trim(),
      currentPassword: formValue.password
    };
    this.auth.changeEmail(request)
    .subscribe({
      next: () => {
        this._state.set('success');
        this.form.enable({ emitEvent: false });
        this.notification.success(this.transloco.translate('changeEmail.successMessage'));
        // The email was saved: if this reload fails, the page only keeps showing the old one.
        this.auth.loadCurrentUser().subscribe({ error: () => {} });
        this.cancel.emit();
      },
      error: (err: HttpErrorResponse) => {
        this._state.set('error');
        const error = readBackendError(err);
        if (error) {
          this.serverError.set(translateServerErrorMessage(error.code, this.transloco));
          this.form.enable({ emitEvent: false });
        } else {
          this.serverError.set(this.transloco.translate('changeEmail.unknownError'));
          this.form.enable({ emitEvent: false });
        }
      }
    });
  }

  clearFeedback() {
    this.serverError.set(null);
    this.fieldErrors.email = null;
    this.fieldErrors.password = null;
  }

}
