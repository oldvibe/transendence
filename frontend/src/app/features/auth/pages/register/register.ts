import { AuthService } from '@/core/auth/auth.service';
import { RegisterRequest, ErrorResponse } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank } from '@/shared/validators/form.validators';
import { HttpErrorResponse } from '@angular/common/http';
import { inject, Component, signal } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';

type RegisterState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

const REGISTER_EMAIL_ERROR_MESSAGES: Record<string, string> = {
    required: 'Email is required.',
    email: 'Enter a valid email address.'
};

const REGISTER_USERNAME_ERROR_MESSAGES: Record<string, string> = {
    required: 'Username is required.',
    notBlank: 'Username cannot be blank.',
    minlength: 'Username must be at least 3 characters.'
};

const REGISTER_PASSWORD_ERROR_MESSAGES: Record<string, string> = {
    required: 'Password is required.',
    minlength: 'Password must be at least 8 characters.',
    notBlank: 'Password cannot be blank.'
};

const REGISTER_TERMS_ERROR_MESSAGES: Record<string, string> = {
    required: 'You must accept the terms and conditions.'
};

const passwordRules = [
    {
        key: 'minLength',
        test: (password: string) => password.length >= 8,
        message: 'auth.register.password.minLength'
    },
    {
        key: 'uppercase',
        test: (password: string) => /[A-Z]/.test(password),
        message: 'auth.register.password.uppercase'
    },
    {
        key: 'lowercase',
        test: (password: string) => /[a-z]/.test(password),
        message: 'auth.register.password.lowercase'
    },
    {
        key: 'digit',
        test: (password: string) => /\d/.test(password),
        message: 'auth.register.password.number'
    }
]

@Component({
    selector: 'app-register',
    imports: [ReactiveFormsModule, RouterLink, TranslocoDirective, MatIconModule, TextFieldComponent],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})

export class Register {

    state: RegisterState = 'idle';
    private readonly authService = inject(AuthService);
    private readonly notificationService = inject(NotificationService);
    private readonly navigation = inject(NavigationService);

    readonly loginUrl = this.navigation.to(APP_ROUTES.login);
    readonly emailErrorMessages = REGISTER_EMAIL_ERROR_MESSAGES;
    readonly usernameErrorMessages = REGISTER_USERNAME_ERROR_MESSAGES;
    readonly passwordErrorMessages = REGISTER_PASSWORD_ERROR_MESSAGES;
    readonly termsErrorMessages = REGISTER_TERMS_ERROR_MESSAGES;

    serverError = signal<{ code: string; message: string } | null>(null);

    fieldErrors = {
        username: null as string | null,
        email: null as string | null,
        password: null as string | null,
        termsAccepted: null as string | null
    };

    form = new FormGroup({
        displayName: new FormControl('', {
            nonNullable: true,
            validators: [Validators.required, Validators.minLength(3), notBlank]
        }),
        email: new FormControl('', {
            nonNullable: true,
            validators: [Validators.required, Validators.email, notBlank]
        }),
        password: new FormControl('', {
            nonNullable: true,
            validators: [Validators.required, Validators.minLength(8), notBlank]
        }),
        termsAccepted: new FormControl(false, {
            nonNullable: true,
            validators: [Validators.requiredTrue]
        })
    });

    updateFieldErrors() {
        this.fieldErrors.username = getFormErrorMessage(this.form.controls.displayName, {
            required: 'Username is required.',
            notBlank: 'Username cannot be blank.',
            minlength: 'Username must be at least 3 characters.'
        });

        this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
            required: 'Email is required.',
            email: 'Enter a valid email address.'
        });

        this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, {
            required: 'Password is required.',
            minlength: 'Password must be at least 8 characters.',
            notBlank: 'Password cannot be blank.'
        });

        this.fieldErrors.termsAccepted = getFormErrorMessage(this.form.controls.termsAccepted, {
            required: 'You must accept the terms and conditions.'
        });
    }

    updateServerFieldErrors(fieldErrors: Record<string, string>) {
        for (const field in fieldErrors) {
            if (field === 'displayName' || field === 'username') {
                this.fieldErrors.username = fieldErrors[field];
            } else if (field === 'email') {
                this.fieldErrors.email = fieldErrors[field];
            } else if (field === 'password') {
                this.fieldErrors.password = fieldErrors[field];
            } else if (field === 'termsAccepted') {
                this.fieldErrors.termsAccepted = fieldErrors[field];
            }
        }
    }

    clearServerFeedback(field: 'username' | 'email' | 'password' | 'termsAccepted') {
        this.serverError.set(null);
        this.fieldErrors[field] = null;
    }

    register() {
        this.state = 'submitting';
        this.serverError.set(null);
        this.clearServerFieldErrors();
        if (this.form.invalid) {
            this.form.markAllAsTouched();
            this.updateFieldErrors();
            this.state = 'error';
            return;
        }

        this.setFormBusy(true);

        const request = this.form.getRawValue() as RegisterRequest;
        this.authService.register(request).subscribe({
            next: (_) => {
                this.setFormBusy(false);
                this.state = 'success';
                this.navigation.goToLoginWithEmail(this.form.controls.email.value);
                this.notificationService.success('Registration successful! You can now log in to your account.');
            },
            error: (error: HttpErrorResponse) => {
                this.setFormBusy(false);
                this.state = 'error';

                const backendError = this.readBackendError(error);

                console.log('Backend error:', backendError);

                // GlobalExceptionHandler uses fieldErrors for bean validation, so map backend names to UI names.
                if (backendError?.code === 'VALIDATION_ERROR' && backendError.fieldErrors) {
                    this.updateServerFieldErrors(backendError.fieldErrors);
                    return;
                }
                if (backendError?.status == 401 && backendError?.code === 'UNAUTHORIZED') {
                    this.serverError.set({
                        code: backendError.code,
                        message: backendError.message || 'Unauthorized access. Please check your credentials.'
                    });
                    console.log('Unauthorized error:', this.serverError());
                    return;
                }
                // AuthService maps duplicate emails to HTTP 409 with the stable CONFLICT code.
                if (backendError?.code === 'CONFLICT' || error.status === 409) {
                    this.serverError.set({
                        code: backendError?.code || 'CONFLICT',
                        message: backendError?.message || 'Email already exists. Please use a different email.'
                    });
                    console.log('Conflict error:', this.serverError());
                    return;
                }

                // Security failures can currently bypass the canonical envelope, so keep a safe fallback.
                this.serverError.set({
                    code: backendError?.code || 'UNKNOWN_ERROR',
                    message: backendError?.message || 'Registration failed. Please try again.',
                });
                console.log('Unknown error:', this.serverError());
            }
        });
    }

    private setFormBusy(isBusy: boolean) {
        if (isBusy) {
            this.form.disable({ emitEvent: false });
        } else {
            this.form.enable({ emitEvent: false });
        }
    }

    private clearServerFieldErrors() {
        this.fieldErrors.username = null;
        this.fieldErrors.email = null;
        this.fieldErrors.password = null;
        this.fieldErrors.termsAccepted = null;
    }

    private readBackendError(error: HttpErrorResponse): ErrorResponse | null {
        const body = error.error;
        if (body && typeof body === 'object' && typeof body.message === 'string') {
            return body as ErrorResponse;
        }
        return null;
    }

    isValidEmail(email: string): boolean {
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        return emailRegex.test(email);
    }

    isStrongPassword(password: string): boolean {
        const passwordRegex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/;
        return passwordRegex.test(password);
    }

}
