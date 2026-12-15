

import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnDestroy, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { interval, Subscription } from 'rxjs';
import QRCode from 'qrcode-generator';
import { AuthService } from '@/core/auth/auth.service';
import { NotificationService } from '@/core/services/notification.service';
import { TextFieldComponent } from '@/shared/components/text-field/text-field';
import { notBlank, readBackendError } from '@/shared/validators/form.validators';
import { translateServerErrorMessage } from '@/shared/forms/form-error-messages';
import { TranslocoService } from '@jsverse/transloco';

type SettingsView = 'overview' | 'setup' | 'recovery' | 'disable';
type Operation = 'setup' | 'enable' | 'disable' | null;

@Component({
  selector: 'app-two-factor-settings',
  imports: [ReactiveFormsModule, TranslocoDirective, TextFieldComponent],
  templateUrl: './two-factor-settings.html',
  styleUrl: './two-factor-settings.scss'
})
export class TwoFactorSettingsComponent implements OnDestroy {
  private readonly auth = inject(AuthService);
  private readonly notification = inject(NotificationService);
  private readonly transloco = inject(TranslocoService);
  private lockoutTimer: Subscription | null = null;
  private copyCooldownTimer: ReturnType<typeof setTimeout> | null = null;

  readonly view = signal<SettingsView>('overview');
  readonly operation = signal<Operation>(null);
  readonly statusReady = signal(false);
  readonly statusLoading = signal(false);
  readonly setupData = signal<{ secret: string; otpauthUri: string } | null>(null);
  readonly qrImage = signal<string | null>(null);
  readonly qrUnavailable = signal(false);
  readonly recoveryCodes = signal<string[]>([]);
  readonly errorMessage = signal<string | null>(null);
  readonly lockoutSeconds = signal(0);
  readonly copyFeedback = signal<string | null>(null);
  readonly copyCooldown = signal(false);
  /** An account that only signs in with Google has no password to confirm with. */
  readonly hasPassword = computed(() => this.auth.currentUser()?.hasPassword ?? true);
  readonly twoFactorEnabled = computed(() => this.auth.currentUser()?.twoFactorEnabled === true);

  readonly enableForm = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^\d{6}$/)]
    })
  });

  readonly disableForm = new FormGroup({
    currentPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank]
    }),
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^\d{6}$/)]
    }),
    confirmed: new FormControl(false, {
      nonNullable: true,
      validators: [Validators.requiredTrue]
    })
  });

  constructor() {
    if (this.auth.currentUser()) {
      this.statusReady.set(true);
    } else {
      this.refreshStatus();
    }
  }

  ngOnDestroy(): void {
    this.lockoutTimer?.unsubscribe();
    if (this.copyCooldownTimer) {
      clearTimeout(this.copyCooldownTimer);
    }
    this.clearSetup();
    this.recoveryCodes.set([]);
    this.disableForm.reset();
  }

  refreshStatus(successMessageKey?: string): void {
    if (this.statusLoading()) {
      return;
    }

    this.statusReady.set(false);
    this.statusLoading.set(true);
    this.auth.loadCurrentUser().subscribe({
      next: () => {
        this.statusLoading.set(false);
        this.statusReady.set(true);
        if (successMessageKey) {
          this.notification.success(this.transloco.translate(successMessageKey));
        }
      },
      error: (error: HttpErrorResponse) => {
        this.statusLoading.set(false);
        this.handleError(error);
      }
    });
  }

  startSetup(): void {
    if (
      this.operation()
      || this.lockoutSeconds() > 0
      || !this.statusReady()
      || this.twoFactorEnabled()
    ) {
      return;
    }

    this.errorMessage.set(null);
    this.copyFeedback.set(null);
    this.clearSetup();
    this.view.set('setup');
    this.operation.set('setup');
    this.auth.setupTwoFactor().subscribe({
      next: (setup) => {
        
        this.setupData.set(setup);
        try {
          const qr = QRCode(0, 'M');
          qr.addData(setup.otpauthUri);
          qr.make();
          this.qrImage.set(qr.createDataURL(6, 4));
        } catch {
          this.qrUnavailable.set(true);
        }
        this.operation.set(null);
      },
      error: (error: HttpErrorResponse) => {
        this.operation.set(null);
        this.view.set('overview');
        this.clearSetup();
        this.handleError(error);
        console.log('Error starting 2FA setup:', error);
      }
    });
  }

  cancelSetup(): void {
    if (this.operation()) {
      return;
    }
    this.clearSetup();
    this.errorMessage.set(null);
    this.view.set('overview');
  }

  enableTwoFactor(): void {
    if (this.enableForm.invalid || this.operation() || this.lockoutSeconds() > 0) {
      this.enableForm.markAllAsTouched();
      return;
    }

    this.operation.set('enable');
    this.errorMessage.set(null);
    this.copyFeedback.set(null);
    const request = this.enableForm.getRawValue();
    this.auth.enableTwoFactor(request).subscribe({
      next: (response) => {
        this.operation.set(null);
        this.enableForm.reset();
        if (!Array.isArray(response.recoveryCodes) || response.recoveryCodes.length === 0) {
          this.clearSetup();
          this.view.set('overview');
          this.errorMessage.set('account.accountSecurity.twoFactor.recoveryCodesMissing');
          this.refreshStatus();
          return;
        }
        this.recoveryCodes.set([...response.recoveryCodes]);
        this.clearSetup();
        this.view.set('recovery');
      },
      error: (error: HttpErrorResponse) => {
        this.operation.set(null);
        this.enableForm.reset();
        this.handleError(error);
      }
    });
  }

  acknowledgeRecoveryCodes(): void {
    if (this.view() !== 'recovery') {
      return;
    }
    this.recoveryCodes.set([]);
    this.view.set('overview');
    this.errorMessage.set(null);
    this.statusReady.set(false);
    this.refreshStatus('account.accountSecurity.twoFactor.enabled');
  }

  openDisable(): void {
    if (!this.statusReady() || !this.twoFactorEnabled() || this.operation()) {
      return;
    }
    this.errorMessage.set(null);
    this.copyFeedback.set(null);
    this.disableForm.reset();
    const password = this.disableForm.controls.currentPassword;
    if (this.hasPassword()) {
      password.enable();
    } else {
      password.disable();
    }
    this.view.set('disable');
  }

  cancelDisable(): void {
    if (this.operation()) {
      return;
    }
    this.disableForm.reset();
    this.errorMessage.set(null);
    this.view.set('overview');
  }

  blockNavigationUntilRecoverySaved(): boolean {
    if (this.view() !== 'recovery') {
      return false;
    }
    this.errorMessage.set('account.accountSecurity.twoFactor.saveBeforeLeaving');
    return true;
  }

  disableTwoFactor(): void {
    if (this.disableForm.invalid || this.operation() || this.lockoutSeconds() > 0) {
      this.disableForm.markAllAsTouched();
      return;
    }

    this.operation.set('disable');
    this.errorMessage.set(null);
    this.auth.disableTwoFactor({
      currentPassword: this.disableForm.controls.currentPassword.value,
      code: this.disableForm.controls.code.value
    }).subscribe({
      next: () => {
        this.operation.set(null);
        this.disableForm.reset();
        this.view.set('overview');
        this.statusReady.set(false);
        this.refreshStatus('account.accountSecurity.twoFactor.disabled');
      },
      error: (error: HttpErrorResponse) => {
        this.operation.set(null);
        this.disableForm.reset();
        this.handleError(error);
      }
    });
  }

  async copySecret(): Promise<void> {
    const secret = this.setupData()?.secret;
    if (!secret) {
      return;
    }
    await this.copyToClipboard(secret, 'account.accountSecurity.twoFactor.secretCopied');
  }

  async copyRecoveryCodes(): Promise<void> {
    const codes = this.recoveryCodes();
    if (codes.length === 0) {
      return;
    }
    await this.copyToClipboard(codes.join('\n'), 'account.accountSecurity.twoFactor.recoveryCopied');
  }

  downloadRecoveryCodes(): void {
    const codes = this.recoveryCodes();
    if (codes.length === 0) {
      return;
    }
    const file = new Blob([`${codes.join('\n')}\n`], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(file);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'atlasmatch-recovery-codes.txt';
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 0);
  }

  private async copyToClipboard(value: string, successKey: string): Promise<void> {
    if (this.copyCooldown()) {
      return;
    }
    this.copyCooldown.set(true);
    this.copyFeedback.set(null);
    try {
      await navigator.clipboard.writeText(value);
      this.copyFeedback.set(successKey);
      this.errorMessage.set(null);
      this.copyCooldownTimer = setTimeout(() => {
        this.copyFeedback.set(null);
        this.copyCooldown.set(false);
        this.copyCooldownTimer = null;
      }, 2000);
    } catch {
      this.copyCooldown.set(false);
      this.errorMessage.set('account.accountSecurity.twoFactor.clipboardError');
    }
  }

  private clearSetup(): void {
    this.setupData.set(null);
    this.qrImage.set(null);
    this.qrUnavailable.set(false);
    this.enableForm.reset();
  }

  private handleError(error: HttpErrorResponse): void {
    const backendError = readBackendError(error);
    const errorCode = backendError?.code?.toUpperCase() ?? '';
    this.errorMessage.set(
      translateServerErrorMessage(errorCode || 'UNKNOWN_ERROR', this.transloco)
    );

    if (error.status === 423 || error.status === 429 || errorCode.includes('LOCKED')) {
      this.startLockout();
    }

    if (error.status === 409 || errorCode.includes('ALREADY_ENABLED')) {
      if (this.view() === 'setup') {
        this.clearSetup();
        this.view.set('overview');
      }
      this.statusReady.set(false);
      this.refreshStatus();
    }
  }

  private startLockout(): void {
    this.lockoutTimer?.unsubscribe();
    this.lockoutSeconds.set(300);
    this.lockoutTimer = interval(1000).subscribe(() => {
      const remaining = this.lockoutSeconds() - 1;
      this.lockoutSeconds.set(Math.max(remaining, 0));
      if (remaining <= 0) {
        this.lockoutTimer?.unsubscribe();
        this.lockoutTimer = null;
      }
    });
  }
}
