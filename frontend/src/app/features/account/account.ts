import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, computed, HostListener, inject, OnInit, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError, validUrl, isHttps } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { APP_ROUTES } from '@/app-routes';
import { Modal } from '@/shared/components/modal/modal';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';

import { ChangeEmailForm } from './components/change-email/change-email';
import { ChangePasswordForm } from './components/change-password/change-password';
import { DeleteAccountForm } from './components/delete-account/delete-account';
import { TwoFactorSettingsComponent } from './components/two-factor-settings/two-factor-settings';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';
type ActiveModal = 'CHANGE_EMAIL' | 'CHANGE_PASSWORD' | 'DELETE_ACCOUNT' | null;

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule,
    TextFieldComponent,
    TranslocoDirective,
    MatIconModule,
    Modal,
    ChangeEmailForm,
    ChangePasswordForm,
    DeleteAccountForm,
    TwoFactorSettingsComponent
  ],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})
export class Account implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  private readonly transloco = inject(TranslocoService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly modalState = signal<ActiveModal>(null);
  private readonly twoFactorSettings = viewChild(TwoFactorSettingsComponent);

  readonly welcome = this.auth.currentUser()?.displayName ? 'Welcome, ' + this.auth.currentUser()?.displayName + '!' : 'Welcome!';

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  displayNameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.displayName);
  emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.email);
  imageErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.image);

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
      validators: [Validators.maxLength(1024), validUrl, isHttps]
    })
  });

  fieldErrors = {
    displayName: null as string | null,
    email: null as string | null,
    image: null as string | null
  };

  constructor() {
    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  ngOnInit() {
    const user = this.auth.currentUser();
    if (user) {
      this.form.patchValue({ displayName: user.displayName, email: user.email, image: user.image });
    }
  }

  private refreshTranslatedFieldErrors() {
    this.displayNameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.displayName);
    this.emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.email);
    this.imageErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.image);

    if (this.form.controls.displayName.invalid && this.fieldErrors.displayName !== null) {
      this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
    }
    if (this.form.controls.email.invalid && this.fieldErrors.email !== null) {
      this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    }
    if (this.form.controls.image.invalid && this.fieldErrors.image !== null) {
      this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, this.imageErrorMessages);
    }
    this.changeDetector.markForCheck();
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
    this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, this.imageErrorMessages);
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
  }

  closeModal() {
    this.modalState.set(null);
  }

  canDeactivate(): boolean {
    return !this.twoFactorSettings()?.blockNavigationUntilRecoverySaved();
  }

  @HostListener('window:beforeunload', ['$event'])
  protectUnsavedRecoveryCodes(event: BeforeUnloadEvent): void {
    if (this.twoFactorSettings()?.blockNavigationUntilRecoverySaved()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }
}
