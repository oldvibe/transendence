import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { APP_ROUTES } from '@/app-routes';
import { TranslocoDirective } from '@jsverse/transloco';
import { TranslocoService } from '@jsverse/transloco';
import { MatIconModule } from '@angular/material/icon';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';

interface Action {
  label: string;
  detail?: string;
  icon?: string;
  destructive: boolean;
  action: () => void;
}

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, TextFieldComponent, TranslocoDirective, MatIconModule, ConfirmDialogue],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})

export class Account implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  private readonly transloco = inject(TranslocoService);
  readonly dialogueOpen = signal(false);

  readonly welcome = computed(() => this.transloco.translate('account.welcome') + ', ' + (this.auth.currentUser()?.displayName
    || this.transloco.translate('account.user')));

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = {
    required: this.transloco.translate('account.errors.displayNameRequired'),
    notBlank: this.transloco.translate('account.errors.displayNameBlank'),
    notWhitespace: this.transloco.translate('account.errors.displayNameWhitespace'),
    minlength: this.transloco.translate('account.errors.displayNameLength')
  };
  readonly emailErrorMessages = {
    required: this.transloco.translate('account.errors.emailRequired'),
    email: this.transloco.translate('account.errors.emailInvalid'),
    notBlank: this.transloco.translate('account.errors.emailBlank'),
    notWhitespace: this.transloco.translate('account.errors.emailWhitespace')
  };
  readonly imageErrorMessages = {
    maxlength: this.transloco.translate('account.errors.imageLength')
  };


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
      validators: [Validators.maxLength(1024)]
    })
  });

  fieldErrors = {
    displayName: null as string | null,
    email: null as string | null,
    image: null as string | null
  };

  readonly actions: Action[] = [
    {
      label: 'account.dangerZone.actions.deleteAccount.title',
      detail: 'account.dangerZone.actions.deleteAccount.detail',
      icon: 'delete',
      destructive: true,
      action: this.deleteAccount.bind(this)
    },
    {
      label: 'account.dangerZone.actions.changePassword.title',
      detail: 'account.dangerZone.actions.changePassword.detail',
      icon: 'lock',
      destructive: false,
      action: () => {
        // Implement change password logic here
      },
    },
    {
      label: 'account.dangerZone.actions.changeEmail.title',
      detail: 'account.dangerZone.actions.changeEmail.detail',
      icon: 'email',
      destructive: false,
      action: () => {
        // Implement change email logic here
      },
    },
  ]

  ngOnInit() {
    const user = this.auth.currentUser();
    if (user) {
      this.form.patchValue({ displayName: user.displayName, email: user.email, image: user.image });
    }
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, {
      required: this.transloco.translate('account.errors.displayNameRequired'),
      notBlank: this.transloco.translate('account.errors.displayNameBlank'),
      notWhitespace: this.transloco.translate('account.errors.displayNameWhitespace'),
      minlength: this.transloco.translate('account.errors.displayNameLength')
    });
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
      required: this.transloco.translate('account.errors.emailRequired'),
      email: this.transloco.translate('account.errors.emailInvalid'),
      notBlank: this.transloco.translate('account.errors.emailBlank'),
      notWhitespace: this.transloco.translate('account.errors.emailWhitespace')
    });
    this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, {
      maxlength: this.transloco.translate('account.errors.imageLength')
    });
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
            this.notification.success(this.transloco.translate('account.updated'));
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
    this.serverError.set(backendError?.message || this.transloco.translate('account.updateFailed'));
  }

  deleteAccount() {
    this._state = 'submitting';
    this.dialogueOpen.set(true);

    return;
    this.auth.deleteUser()
    .subscribe({
      next: () => {
        this.notification.success('account deleted');
      },
      error: (error: HttpErrorResponse) => {
        
      } 
    })
  }

  logout() {
    this.auth.logout();
    void this.navigation.goto(APP_ROUTES.login);
  }
}
