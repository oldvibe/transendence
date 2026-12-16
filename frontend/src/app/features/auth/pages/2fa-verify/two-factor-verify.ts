
import { Component, signal } from '@angular/core'
import { inject } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';
import { FormControl, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';
import { HttpErrorResponse } from '@angular/common/http';
import { getFormErrorMessage } from '@/shared/validators/form.validators';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { handleServerError } from '@/shared/errors/server-error-handler';

/** Six digits from the authenticator app, or a recovery code. */
const CODE_PATTERN = /^\s*(\d{6}|[A-Za-z0-9-]{8,32})\s*$/;

type state = 'idle' | 'submitting' | 'success' | 'error';

@Component({
  selector: 'app-two-factor-verify',
  templateUrl: './two-factor-verify.html',
  styleUrl: './two-factor-verify.scss',
  imports: [
    TranslocoDirective,
    ErrorMessage,
    ReactiveFormsModule,
    TextFieldComponent
  ],
})

export class TwoFactorVerify {
  private readonly auth = inject(AuthService);
  private readonly navigation = inject(NavigationService);
  readonly state = signal<state>('idle');
  private readonly transloco = inject(TranslocoService);

  protected codeErrorMessages = translateFormErrorMessages(this.transloco,
    FORM_ERROR_MESSAGE_KEYS.twoFactor.code);

  readonly serverError = signal<string | null>(null);
  protected codeError: string | null = null;

  protected form = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(CODE_PATTERN)]
    })
  });

  /** Completes the pending login, loads the user, and opens the page they asked for. */
  verify(): void {
    if (this.form.invalid) {
      this.state.set('error');
      this.state.set('error');
      this.form.markAllAsTouched();
      return;
    }
  
    this.setFormBusy(true);
    this.state.set('submitting');
    this.state.set('submitting');
    this.serverError.set(null);
    const code = this.form.getRawValue().code.trim();
    this.auth.verifyTwoFactorCode({ code }).subscribe({
      next: () => {
        this.auth.loadCurrentUser().subscribe({
          next: () => {
            this.state.set('success');
            this.state.set('success');
            this.clearFeedback();
            this.navigation.continueAfterAuth();
          },
          error: (error) => {
            this.state.set('error');
            this.state.set('error');
            this.serverError.set(handleServerError(error, this.transloco));
            this.clearFeedback();
          }
        });
      },
      error: (error: HttpErrorResponse) => {
        this.state.set('error');
        this.state.set('error');
        this.serverError.set(handleServerError(error, this.transloco));
        this.clearFeedback();
      }
    });
  }

  clearFeedback() {
    this.setFormBusy(false);
    this.codeError = null;
  }

  updateFieldErrors(): void {
    this.codeError = getFormErrorMessage(this.form.controls.code, this.codeErrorMessages);
  }

  private setFormBusy(isBusy: boolean): void {
    if (isBusy) {
      this.form.disable({ emitEvent: false });
    } else {
      this.form.enable({ emitEvent: false });
    }
  }


  constructor() {
    this.transloco.langChanges$
    .pipe(takeUntilDestroyed())
    .subscribe(() => {
      this.codeErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.twoFactor.code);
      if (this.form.controls.code.invalid) {
        this.updateFieldErrors();
      }
    });
  }
}

