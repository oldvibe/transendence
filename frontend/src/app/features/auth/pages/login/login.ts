import { AuthService } from '@/core/auth/auth.service';
import { LoginRequest } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

import { NotificationService } from '@/core/services/notification.service';

type LoginState = 'idle' | 'submitting' | 'loading' | 'success' | 'error';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, TranslocoDirective],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {

  state: LoginState = 'idle';
  
  private readonly authService = inject(AuthService);

  form = new FormGroup({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    })
  });

  fieldErrors = {
    email: null as string | null,
    password: null as string | null
  };

  serverError = signal<{ code: string; message: string } | null>(null);
  ngOnInit() {
    const email = history['state']?.email;
  
    if (typeof email === 'string') {
      this.form.controls.email.setValue(email);
    }
  }

  updateFieldErrors() {
    this.fieldErrors.email = getFormErrorMessage(this.form.controls.email, {
      required: 'Email is required.',
      email: 'Enter a valid email address.'
    });

    this.fieldErrors.password = getFormErrorMessage(this.form.controls.password, {
      required: 'Password is required.',
      notBlank: 'Password cannot be blank.'
    });
  }

  login() {
    this.state = 'submitting';

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.updateFieldErrors();
      this.state = 'error';
      return;
    }

    const request = this.form.getRawValue() as LoginRequest;

    this.authService.login(request).subscribe({
      next: (response) => {
        console.log('Login successful:', response);
        this.authService.setAccessToken(response.accessToken);
        this.authService.setRefreshToken(response.refreshToken);        
        this.authService.loadCurrentUser().subscribe({
          next: (user) => {
            console.log('Current user loaded:', user);
            this.authService.setCurrentUser(user);
            this.state = 'success';
          },
          error: (error) => {
            console.error('Failed to load current user:', error);
            this.state = 'error'; 
            
          }
        });
      },
      error: (error) => {
        console.error('Login failed:', error);
        this.state = 'error';
      }
    });
  }

}

