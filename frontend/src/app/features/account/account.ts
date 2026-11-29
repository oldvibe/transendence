import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Dialog } from '@angular/cdk/dialog';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { APP_ROUTES } from '@/app-routes';
import { Modal } from '@/shared/components/modal/modal';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';
type ActiveModal = 'CHANGE_EMAIL' | 'CHANGE_PASSWORD' | 'DELETE_ACCOUNT' | null;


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
  private readonly dialog = inject(Dialog);
  readonly modalState = signal<ActiveModal>(null);
  readonly welcome = 'Welcome, ' + this.auth.currentUser()?.displayName + '!';

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = {
    required: 'account.errors.displayNameRequired',
    notBlank: 'account.errors.displayNameBlank',
    notWhitespace: 'account.errors.displayNameWhitespace',
    minlength: 'account.errors.displayNameLength'
  };
  readonly emailErrorMessages = {
    required: 'account.errors.emailRequired',
    email: 'account.errors.emailInvalid',
    notBlank: 'account.errors.emailBlank',
    notWhitespace: 'account.errors.emailWhitespace'
  };
  readonly imageErrorMessages = {
    maxlength: 'account.errors.imageLength'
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

  ngOnInit() {
    const user = this.auth.currentUser();
    if (user) {
      this.form.patchValue({ displayName: user.displayName, email: user.email, image: user.image });
    }
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, {
      required: 'account.errors.displayNameRequired',
      notBlank: 'account.errors.displayNameBlank',
      notWhitespace: 'account.errors.displayNameWhitespace',
      minlength: 'account.errors.displayNameLength'
    });
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
      required: 'account.errors.emailRequired',
      email: 'account.errors.emailInvalid',
      notBlank: 'account.errors.emailBlank',
      notWhitespace: 'account.errors.emailWhitespace'
    });
    this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, {
      maxlength: 'account.errors.imageLength'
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
    if (this._state === 'submitting') {
      return;
    }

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
            this.notification.success('account.updated');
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
    this.serverError.set(backendError?.message || 'account.updateFailed');
  }

  deleteAccount() {
    if (this._state === 'submitting') {
      return;
    }
  }

  logout() {
    this.auth.logout();
    void this.navigation.goto(APP_ROUTES.login);
  }

  openModal(modalType: ActiveModal) {
    this.modalState.set(modalType);
    console.log('Opening modal:', modalType);
  }

  closeModal() {
    this.modalState.set(null);
  }
}
