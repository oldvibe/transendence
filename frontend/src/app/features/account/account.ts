import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { getFormErrorMessage, notBlank, notWhitespace, readBackendError } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { APP_ROUTES } from '@/app-routes';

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

const ACCOUNT_IMAGE_ERROR_MESSAGES: Record<string, string> = {
  maxlength: 'Image URL must be at most 1024 characters.'
};

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, TextFieldComponent],
  templateUrl: './account.html',
  styleUrl: './account.scss'
})

export class Account implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly navigation = inject(NavigationService);
  
  state: AccountState = 'idle';
  serverError = signal<string | null>(null);
  readonly displayNameErrorMessages = ACCOUNT_DISPLAY_NAME_ERROR_MESSAGES;
  readonly emailErrorMessages = ACCOUNT_EMAIL_ERROR_MESSAGES;
  readonly imageErrorMessages = ACCOUNT_IMAGE_ERROR_MESSAGES;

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
    this.fieldErrors.image = getFormErrorMessage(this.form.controls.image, {
      maxlength: 'Image URL must be at most 1024 characters.'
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
    this.state = 'submitting';
    this.clearFeedback();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this.state = 'error';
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

  logout() {
    this.auth.logout();
    void this.navigation.goto(APP_ROUTES.login);
  }
}
