import { HttpErrorResponse, HttpEventType } from '@angular/common/http';
import { Dialog } from '@angular/cdk/dialog';
import { Component, computed, effect, HostListener, inject, OnDestroy, OnInit, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { AuthService } from '@/core/auth/auth.service';
import { User } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError, trimmedMinLength } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { LanguageService } from '@/core/services/language.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { APP_ROUTES } from '@/app-routes';
import { Modal } from '@/shared/components/modal/modal';
import { FORM_ERROR_MESSAGE_KEYS, translateFormErrorMessages } from '@/shared/forms/form-error-messages';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { ChangeEmailForm } from './components/change-email/change-email';
import { ChangePasswordForm } from './components/change-password/change-password';
import { DeleteAccountForm } from './components/delete-account/delete-account';
import { TwoFactorSettingsComponent } from './components/two-factor-settings/two-factor-settings';
import { Avatar } from '@/shared/components/avatar/avatar';
import { LanguageSwitcher } from '@/shared/components/language-switcher/language-switcher';
import { ThemeToggle } from '@/shared/components/theme-toggle/theme-toggle';
import { handleServerError } from '@/shared/errors/server-error-handler';
import { ProgressBar } from '@/shared/components/progress-bar/progress-bar';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';
type AccountSection = 'profile' | 'photo' | 'preferences' | 'security' | 'delete';

interface AccountLink {
  path: string;
  icon: string;
  labelKey: string;
  danger?: boolean;
}

const SUPPORTED_AVATAR_TYPES = ['image/jpeg', 'image/png'];
const MAX_AVATAR_SIZE = 5 * 1024 * 1024; // 5 MB

const SECTION_DESCRIPTIONS: Record<AccountSection, string> = {
  profile: 'account.header.description',
  photo: 'account.avatar.chooseFile',
  preferences: 'account.quickSettings.description',
  security: 'account.accountSecurity.description',
  delete: 'account.dangerZone.description',
};

type ActiveModal = 'CHANGE_EMAIL' | 'CHANGE_PASSWORD' | 'DELETE_ACCOUNT' | null;

@Component({
  selector: 'app-account',
  imports: [
    ReactiveFormsModule,
    TextFieldComponent,
    TranslocoDirective,
    Modal,
    ProgressBar,
    ChangeEmailForm,
    ChangePasswordForm,
    DeleteAccountForm,
    TwoFactorSettingsComponent,
    Avatar,
    LanguageSwitcher,
    ThemeToggle,
    RouterLink,
    RouterLinkActive,
  ],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})
export class Account implements OnInit, OnDestroy {
  protected readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(Dialog);
  private readonly transloco = inject(TranslocoService);
  readonly language = inject(LanguageService);
  readonly APP_ROUTES = APP_ROUTES;
  readonly currentUser = this.auth.currentUser;
  readonly isAdmin = computed(() => this.currentUser()?.roles?.includes('ADMIN') ?? false);
  readonly avatarPreview = signal<string | null>(null);
  readonly avatarError = signal<string | null>(null);
  readonly avatarBusy = signal<'uploading' | 'removing' | false>(false);
  private avatarFile: File | null = null;
  readonly modalState = signal<ActiveModal>(null);
  private readonly twoFactorSettings = viewChild(TwoFactorSettingsComponent);
  readonly avatarProgress = signal<number | null>(null);
  uploading = false;

  private readonly route = inject(ActivatedRoute);
  private readonly routeData = toSignal(this.route.data, { initialValue: this.route.snapshot.data });
  readonly section = computed<AccountSection>(() => (this.routeData()['section'] as AccountSection) ?? 'profile');

  readonly links: readonly AccountLink[] = [
    { path: APP_ROUTES.accountProfile, icon: 'person', labelKey: 'account.nav.profile' },
    { path: APP_ROUTES.accountPhoto, icon: 'photo_camera', labelKey: 'account.nav.photo' },
    { path: APP_ROUTES.accountPreferences, icon: 'tune', labelKey: 'account.nav.preferences' },
    { path: APP_ROUTES.accountSecurity, icon: 'shield', labelKey: 'account.nav.security' },
    { path: APP_ROUTES.accountDelete, icon: 'delete_forever', labelKey: 'account.nav.delete', danger: true },
  ];

  readonly sectionDescriptionKey = computed(() => SECTION_DESCRIPTIONS[this.section()]);

  private readonly _state = signal<AccountState>('idle');
  get state(): AccountState { return this._state(); }

  serverError = signal<string | null>(null);
  displayNameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.displayName);
  emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.email);

  form = new FormGroup({
    displayName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, trimmedMinLength(3), notBlank, notWhitespace]
    })
  });

  fieldErrors = {
    displayName: null as string | null,
    email: null as string | null
  };

  constructor() {
    effect(() => this.syncDisplayName(this.auth.currentUser()));

    this.transloco.langChanges$
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.refreshTranslatedFieldErrors());
  }

  ngOnInit() {
    this.syncDisplayName(this.auth.currentUser());
  }

  private syncDisplayName(user: User | null): void {
    if (!user || (this.form.dirty && !this.form.disabled)) return;
    this.form.patchValue({ displayName: user.displayName });
  }

  ngOnDestroy(): void { this.clearPreview(); }

  selectAvatar(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    this.clearPreview();
    this.avatarError.set(null);
    
    if (!file) { 
      return;
    }

    if (!SUPPORTED_AVATAR_TYPES.includes(file.type) || file.size > MAX_AVATAR_SIZE) {
      this.avatarError.set('account.avatar.invalidFile');
      input.value = '';
      return;
    }

    this.avatarFile = file;
    input.value = '';
    this.avatarPreview.set(URL.createObjectURL(file));
  }

  uploadAvatar(): void {
    if (!this.avatarFile || this.avatarBusy()) {
      return;
    }
    const file = this.avatarFile;
    this.avatarBusy.set('uploading');
    this.avatarError.set(null);
    this.auth.uploadCurrentUserAvatar(file).subscribe({
      next: (event) => {
        if (event.type === HttpEventType.Response) {
          this.refreshCurrentUserAfterAvatarChange(
            'account.avatar.uploadSuccess',
            'account.avatar.uploadRefreshFailed',
          );
        } else if (event.type === HttpEventType.UploadProgress) {
          this.uploading = true;
          if (event.total) {
            this.avatarProgress.set(Math.round((event.loaded / event.total) * 100));
          } else {
            this.avatarProgress.set(null)
          }
        }
      },
      error: (error) => {
        this.avatarBusy.set(false);
        this.avatarError.set(handleServerError(error, this.transloco));
      }
    })
  }

  removeAvatar(): void {
    if (this.avatarBusy() || !this.currentUser()?.image) {
      return;
    }

    this.dialog.open(ConfirmDialogue, {
      data: {
        prompt: this.transloco.translate('account.avatar.confirmRemove'),
        confirm: this.transloco.translate('account.avatar.remove'),
        cancel: this.transloco.translate('account.avatar.cancel'),
      },
    }).closed.subscribe((confirmed) => {
      if (confirmed === true) {
        this.removeCurrentUserAvatar();
      }
    });
  }

  private removeCurrentUserAvatar(): void {
    this.avatarBusy.set('removing');
    this.avatarError.set(null);
    this.auth.removeCurrentUserAvatar().subscribe({
      next: () => this.refreshCurrentUserAfterAvatarChange(
        'account.avatar.removeSuccess',
        'account.avatar.removeRefreshFailed',
      ),
      error: () => {
        this.avatarBusy.set(false);
        this.avatarError.set('account.avatar.removeFailed');
      },
    });
  }

  private refreshCurrentUserAfterAvatarChange(successMessageKey: string, errorMessageKey: string): void {
    this.auth.loadCurrentUser().subscribe({
      next: () => {
        this.avatarBusy.set(false);
        this.clearPreview();
        this.notification.success(this.transloco.translate(successMessageKey));
        
      },
      error: () => {
        this.avatarBusy.set(false);
        this.avatarError.set(errorMessageKey);
      },
      complete: () => {
        this.avatarProgress.set(null);
      }
    });
  }

  private clearPreview(): void {
    const preview = this.avatarPreview();
    if (preview) URL.revokeObjectURL(preview);
    this.avatarPreview.set(null);
    this.avatarFile = null;
  }

  private refreshTranslatedFieldErrors(): void {
    this.displayNameErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.displayName);
    this.emailErrorMessages = translateFormErrorMessages(this.transloco, FORM_ERROR_MESSAGE_KEYS.account.email);

    if (this.form.controls.displayName.invalid && this.fieldErrors.displayName !== null) {
      this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
    }
  }

  updateFieldErrors() {
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, this.displayNameErrorMessages);
  }

  clearFeedback() {
    this.serverError.set(null);
  }

  changeDirection(event: Event): void {
    const preference = (event.target as HTMLSelectElement).value;
    if (preference === 'auto' || preference === 'ltr' || preference === 'rtl') {
      this.language.setDirection(preference);
    }
  }

  hasChanges() {
    const user = this.auth.currentUser();
    const values = this.form.getRawValue();
    return !!user && values.displayName.trim() !== user.displayName;
  }

  updateAccount() {
    if (this._state() === 'submitting') {
      return;
    }

    this._state.set('submitting');
    this.clearFeedback();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this._state.set('error');
      return;
    }

    this.form.disable({ emitEvent: false });
    const values = this.form.getRawValue();
    this.auth.patchUser({
      displayName: values.displayName,
    }).subscribe({
      next: () => {
        this.auth.loadCurrentUser().subscribe({
          next: () => {
            this._state.set('success');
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
    this._state.set('error');
    this.form.enable({ emitEvent: false });
    this.serverError.set(handleServerError(error, this.transloco));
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
}
