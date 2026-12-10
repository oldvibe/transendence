
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '@/core/auth/auth.service';
import { ChangeDetectorRef, Component, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { notBlank, getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';

type ChangeEmailFormState = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-change-email',
  templateUrl: './change-email.html',
  styleUrl: '../form-styles.scss',
  imports: [
    ReactiveFormsModule,
    TranslocoDirective,
    TextFieldComponent
  ]
})
export class ChangeEmailForm {
  private readonly auth = inject(AuthService);
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly cancel = output<void>();
  private _state: ChangeEmailFormState = 'idle';

  get state(): ChangeEmailFormState {
    return this._state;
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
    this._state = 'submitting';
  }

  clearFeedback() {
    this.serverError.set(null);
    this.fieldErrors.email = null;
    this.fieldErrors.password = null;
  }

}
