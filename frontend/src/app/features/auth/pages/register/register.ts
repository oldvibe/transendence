import { AuthService } from '@/core/auth/auth.service';
import { inject } from '@angular/core';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-register',
    imports: [FormsModule, RouterLink, TranslocoDirective],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})

export interface RegisterState {
    state: 'idle' | 'loading' | 'success' | 'error';
    message?: string;
}

export interface RegisterError {
    field: 'username' | 'email' | 'password' | 'termsAccepted';
    message: string;
}

export class Register {
    username: string = '';
    email: string = '';
    password: string = '';
    termsAccepted: boolean = false;
    registerState: RegisterState = { state: 'idle' };
    registerErrors: RegisterError[] = [];
    private readonly authService = inject(AuthService);

    register() {
        if (!this.termsAccepted) {
            alert('You must accept the terms and conditions to register.');
            return;
        }
        if (this.username.length < 3) {
            alert('Username must be at least 3 characters long.');
            return;
        }
        if (!this.isValidEmail(this.email)) {
            alert('Please enter a valid email address.');
            return;
        }
        if (!this.isStrongPassword(this.password)) {
            alert('Password must be at least 8 characters long and contain at least one uppercase letter, one lowercase letter, and one number.');
            return;
        }

        console.log('Registering user:', this.username, this.email, this.password, this.termsAccepted);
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
