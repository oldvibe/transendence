import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, HostListener, inject, OnDestroy, OnInit, signal, viewChild } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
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
export class Account implements OnInit, OnDestroy {
  protected readonly auth = inject(AuthService);
  private readonly http = inject(HttpClient);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  readonly currentUser = this.auth.currentUser;
  readonly avatarPreview = signal<string | null>(null);
  readonly avatarError = signal<string | null>(null);
  readonly avatarBusy = signal(false);
  private avatarFile: File | null = null;
  readonly modalState = signal<ActiveModal>(null);
  private readonly twoFactorSettings = viewChild(TwoFactorSettingsComponent);

  readonly welcome = this.auth.currentUser()?.displayName ? 'Welcome, ' + this.auth.currentUser()?.displayName + '!' : 'Welcome!';

  private _state: AccountState = 'idle';
  get state(): AccountState { return this._state; }

  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = FORM_ERROR_MESSAGE_KEYS.account.displayName;
  readonly emailErrorMessages = FORM_ERROR_MESSAGE_KEYS.account.email;

  form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(3), notBlank, notWhitespace]
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, notBlank, notWhitespace]
    })
  });

  fieldErrors = {
    displayName: null as string | null,
    email: null as string | null
  };

  ngOnInit() {
    const user = this.auth.currentUser();
    if (user) {
      this.form.patchValue({ displayName: user.displayName, email: user.email });
    }
  }

  ngOnDestroy(): void { this.clearPreview(); }

  selectAvatar(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    this.clearPreview();
    this.avatarError.set(null);
    if (!file) return;
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      this.avatarError.set('Choose a JPEG or PNG image of at most 5 MiB.');
      input.value = '';
      return;
    }
    this.avatarFile = file;
    this.avatarPreview.set(URL.createObjectURL(file));
  }

  uploadAvatar(): void {
    if (!this.avatarFile || this.avatarBusy()) return;
    const body = new FormData();
    body.append('file', this.avatarFile);
    this.avatarBusy.set(true);
    this.avatarError.set(null);
    this.http.post('/api/v1/users/me/avatar', body).subscribe({
      next: () => this.auth.loadCurrentUser().subscribe({
        next: () => { this.avatarBusy.set(false); this.clearPreview(); this.notification.success('Profile image updated.'); },
        error: () => { this.avatarBusy.set(false); this.avatarError.set('Image saved, but the profile could not be refreshed.'); }
      }),
      error: (error: HttpErrorResponse) => { this.avatarBusy.set(false); this.avatarError.set(readBackendError(error)?.message || 'Image upload failed.'); }
    });
  }

  removeAvatar(): void {
    if (this.avatarBusy() || !window.confirm('Remove your profile image?')) return;
    this.avatarBusy.set(true);
    this.avatarError.set(null);
    this.http.delete('/api/v1/users/me/avatar').subscribe({
      next: () => this.auth.loadCurrentUser().subscribe({
        next: () => { this.avatarBusy.set(false); this.clearPreview(); this.notification.success('Profile image removed.'); },
        error: () => { this.avatarBusy.set(false); this.avatarError.set('Image removed, but the profile could not be refreshed.'); }
      }),
      error: () => { this.avatarBusy.set(false); this.avatarError.set('Could not remove the profile image.'); }
    });
  }

  private clearPreview(): void {
    const preview = this.avatarPreview();
    if (preview) URL.revokeObjectURL(preview);
    this.avatarPreview.set(null);
    this.avatarFile = null;
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, this.emailErrorMessages);
  }

  clearFeedback() {
    this.serverError.set(null);
  }

  hasChanges() {
    const user = this.auth.currentUser();
    const values = this.form.getRawValue();
    return !!user && (
      values.displayName.trim() !== user.displayName
      || values.email.trim() !== user.email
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
      email: values.email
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
