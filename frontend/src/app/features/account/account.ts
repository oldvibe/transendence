import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Dialog } from '@angular/cdk/dialog';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { ConfirmDialogue, DialogueConfig } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { APP_ROUTES } from '@/app-routes';
import { TranslocoDirective } from '@jsverse/transloco';
import { TranslocoService } from '@jsverse/transloco';
import { MatIconModule } from '@angular/material/icon';
import { Modal } from '@/shared/components/modal/modal';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';
type ActiveModal = 'CHANGE_EMAIL' | 'CHANGE_PASSWORD' | 'DELETE_ACCOUNT' | null;

interface Action {
  label: string;
  detail?: string;
  icon?: string;
  destructive: boolean;
  dialogueConfig: DialogueConfig | null;
  action: () => void;
}

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule,
    TextFieldComponent,
    TranslocoDirective,
    MatIconModule,
    Modal,
  ],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})

export class Account implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  private readonly transloco = inject(TranslocoService);
  private readonly dialog = inject(Dialog);
  readonly modalState = signal<ActiveModal>(null);
  readonly welcome = 'Welcome, ' + this.auth.currentUser()?.displayName + '!';

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = {
    required: ('account.errors.displayNameRequired'),
    notBlank: ('account.errors.displayNameBlank'),
    notWhitespace: ('account.errors.displayNameWhitespace'),
    minlength: ('account.errors.displayNameLength')
  };
  readonly emailErrorMessages = {
    required: ('account.errors.emailRequired'),
    email: ('account.errors.emailInvalid'),
    notBlank: ('account.errors.emailBlank'),
    notWhitespace: ('account.errors.emailWhitespace')
  };
  readonly imageErrorMessages = {
    maxlength: ('account.errors.imageLength')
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

  readonly securityActions: Action[] = [
    {
      label: 'account.accountSecurity.actions.changeEmail.title',
      detail: 'account.accountSecurity.actions.changeEmail.detail',
      icon: 'delete',
      destructive: false,
      action: () => console.log('changing email...'),
      dialogueConfig: null,
    },
    {
      label: 'account.accountSecurity.actions.changePassword.title',
      detail: 'account.accountSecurity.actions.changePassword.detail',
      icon: 'lock',
      destructive: false,
      action: () => console.log('changing password...'),
      dialogueConfig: null,
    }
  ];

  readonly dangerActions: Action[] = [
    {
      label: 'account.dangerZone.actions.deleteAccount.title',
      detail: 'account.dangerZone.actions.deleteAccount.detail',
      icon: 'delete',
      destructive: true,
      dialogueConfig: {
        prompt: this.transloco.translate('account.dangerZone.actions.deleteAccount.dialogue.prompt'),
        typed: {
          prompt: this.transloco.translate('defaults.dialogue.typedDialogue.prompt', {
            confirmationText: 'DELETE'
          }),
          typeText: 'DELETE'
        }
      },
      action: () => this.deleteAccount()
    }
  ];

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

  runAction(action: Action): void {
    if (!action.dialogueConfig) {
      action.action();
      return;
    }

    const ref = this.dialog.open(ConfirmDialogue, {
      data: action.dialogueConfig,
      role: 'alertdialog',
      ariaLabelledBy: 'confirm-dialogue-prompt',
      width: 'min(calc(100vw - 2rem), 32rem)',
    });

    ref.closed.subscribe((confirmed: any) => {
      if (confirmed) {
        action.action();
      }
    });
  }

  changeEmail() {
    this.isModalOpen.set(true);
  }

  deleteAccount() {
    if (this._state === 'submitting') {
      return;
    }

    this._state = 'submitting';
    this.auth.deleteUser()
    .subscribe({
      next: () => {
        this.notification.success('account deleted');
      },
      error: (error: HttpErrorResponse) => {
        this._state = 'error';
        this.notification.error(readBackendError(error)?.message || error.message);
      } 
    })
  }

  logout() {
    this.auth.logout();
    void this.navigation.goto(APP_ROUTES.login);
  }

  openModal(modalType: ActiveModal) {
    this.modalState.set(modalType);
  }
}
