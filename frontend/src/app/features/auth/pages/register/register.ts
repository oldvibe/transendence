import { AuthService } from '@/core/auth/auth.service';
import { RegisterRequest, ErrorResponse } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank } from '@/shared/validators/form.validators';
import { inject, Component, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { TranslocoDirective } from '@jsverse/transloco';

type RegisterState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

type FieldServerError = {
    field: string;
    message: string;
}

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
    imports: [ReactiveFormsModule, RouterLink, TranslocoDirective],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})
export class Register {
    
    state: RegisterState = 'idle';
    private readonly authService = inject(AuthService);
    private router = inject(Router);

    filedServeError = signal<FieldServerError | null>(null);
    formError = signal<string | null>(null);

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
            validators: [Validators.required, Validators.email]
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

    updateServerError() {
        const serverError = this.filedServeError();
        if (serverError) {
            if (serverError.field === 'username') {
                this.fieldErrors.username = serverError.message;
            } else if (serverError.field === 'email') {
                this.fieldErrors.email = serverError.message;
            } else if (serverError.field === 'password') {
                this.fieldErrors.password = serverError.message;
            }
        }
    }

    register() {
        this.state = 'submitting';
        if (this.form.invalid) {
            this.form.markAllAsTouched();
            this.updateFieldErrors();
            this.state = 'error';
            return;
        }

        const request = this.form.getRawValue() as RegisterRequest;

        this.authService.register(request).subscribe({
            next: (response) => {
                this.state = 'success';
                console.log('Registration successful:', response);
                this.router.navigate(['/login']);
            },
            error: (error: ErrorResponse) => {
                this.state = 'error';
                if (error.fieldErrors && error.fieldErrors) {
                    this.filedServeError.set({ field: error.fieldErrors.name, message: error.message });
                } else if (error.message) {
                    this.formError.set(error.message);
                }
            }
        });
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
