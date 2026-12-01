
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '@/core/auth/auth.service';
import { Component, inject, signal } from '@angular/core';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective } from '@jsverse/transloco';
import { ToastContainer } from '@/shared/components/toast/toast';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS } from '@/shared/forms/form-error-messages';

type ChangeEmailFormState = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-change-email',
  templateUrl: './change-email.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    ToastContainer,
    TextFieldComponent
  ]
})
export class ChangeEmailForm {
  private readonly auth = inject(AuthService);
  private _state: ChangeEmailFormState = 'idle';

  get state(): ChangeEmailFormState {
    return this._state;
  }

  serverError = signal<string | null>(null);
  readonly emailErrorMessages = FORM_ERROR_MESSAGE_KEYS.changeEmail.email;
  readonly passwordErrorMessages = FORM_ERROR_MESSAGE_KEYS.changeEmail.password;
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

  updateFieldErrors() {
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
  }

  changeEmail() {
    this._state = 'submitting';
  }

  clearFeedback() {
    this.serverError.set(null);
    this.fieldErrors.email = null;
    this.fieldErrors.password = null;
  }

}
