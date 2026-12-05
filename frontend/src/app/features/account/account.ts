import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';

type AccountState = 'idle' | 'submitting' | 'success' | 'error';

const ACCOUNT_DISPLAY_NAME_ERROR_MESSAGES: Record<string, string> = {
  required: 'Display name is required.',
  notBlank: 'Display name cannot be blank.',
  notWhitespace: 'Display name cannot contain only whitespace.',
  minlength: 'Display name must be at least 3 characters.'
};

const ACCOUNT_EMAIL_ERROR_MESSAGES: Record<string, string> = {
  required: 'Email is required.',
  email: 'Enter a valid email address.',
  notBlank: 'Email cannot be blank.',
  notWhitespace: 'Email cannot contain only whitespace.'
};

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, TextFieldComponent],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})

export class Account implements OnInit, OnDestroy {
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly http = inject(HttpClient);
  readonly currentUser = this.auth.currentUser;
  readonly avatarPreview = signal<string | null>(null);
  readonly avatarError = signal<string | null>(null);
  readonly avatarBusy = signal(false);
  private avatarFile: File | null = null;
  
  state: AccountState = 'idle';
  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = ACCOUNT_DISPLAY_NAME_ERROR_MESSAGES;
  readonly emailErrorMessages = ACCOUNT_EMAIL_ERROR_MESSAGES;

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
    this.avatarBusy.set(true); this.avatarError.set(null);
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
    this.fieldErrors.displayName = getFormErrorMessage(this.form.controls.displayName, {
      required: 'Display name is required.',
      notBlank: 'Display name cannot be blank.',
      notWhitespace: 'Display name cannot contain only whitespace.',
      minlength: 'Display name must be at least 3 characters.'
    });
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
      required: 'Email is required.',
      email: 'Enter a valid email address.',
      notBlank: 'Email cannot be blank.',
      notWhitespace: 'Email cannot contain only whitespace.'
    });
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
    this.state = 'submitting';
    this.clearFeedback();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this.state = 'error';
      return;
    }

    this.form.disable({ emitEvent: false });
    this.auth.patchUser(this.form.getRawValue()).subscribe({
      next: () => {
        this.auth.loadCurrentUser().subscribe({
          next: () => {
            this.state = 'success';
            this.form.markAsPristine();
            this.notification.success('Your account has been updated.');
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
    this.state = 'error';
    this.form.enable({ emitEvent: false });
    this.serverError.set(backendError?.message || 'Account update failed. Please try again.');
  }

  welcome() {
    return 'Welcome, ' + (this.auth.currentUser()?.displayName || 'User');
  }
}

