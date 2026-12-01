import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Component, output } from '@angular/core';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective } from '@jsverse/transloco';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS } from '@/shared/forms/form-error-messages';

type DeleteAccountFormState = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-delete-account',
  templateUrl: './delete-account.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    TextFieldComponent
  ]
})
export class DeleteAccountForm {
  private _state: DeleteAccountFormState = 'idle';

  get state(): DeleteAccountFormState {
    return this._state;
  }

  readonly cancel = output<void>();
  readonly passwordErrorMessages = FORM_ERROR_MESSAGE_KEYS.deleteAccount.password;
  readonly form = new FormGroup({
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    })
  });

  fieldErrors = {
    password: null as string | null
  };

  updateFieldErrors() {
    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, this.passwordErrorMessages);
  }

  deleteAccount() {
    this._state = 'submitting';
  }

  clearFeedback() {
    this.fieldErrors.password = null;
  }
}