import { AuthService } from '@/core/auth/auth.service';
import { LoginRequest } from '@/core/auth/auth.models';
import { getFormErrorMessage, notBlank } from '@/shared/validators/form.validators';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Component, inject } from '@angular/core';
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
  private readonly notificationService = inject(NotificationService);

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
      next: () => {
        this.state = 'success';
      },
      error: () => {
        this.state = 'error';
      }
    });
  }

}

