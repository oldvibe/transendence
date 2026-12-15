import { ChangeDetectorRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { APP_ROUTES } from '@/app-routes';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';
import { NotificationService } from '@/core/services/notification.service';
import { translocoTesting } from '@/testing/transloco-testing';
import { Login } from './login';

describe('Login with two-factor authentication', () => {
  it('asks for the code after Google sign-in and keeps the page to return to', () => {
    const auth = { googleLogin: vi.fn(() => of({ twoFactorRequired: true })), getUser: vi.fn() };
    const navigation = { goto: vi.fn(), to: vi.fn(), readReturnUrl: () => '/trips' };
    TestBed.configureTestingModule({
      imports: [translocoTesting()],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: NavigationService, useValue: navigation },
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: convertToParamMap({}) } } },
        { provide: ChangeDetectorRef, useValue: { markForCheck: vi.fn(), detectChanges: vi.fn() } },
        { provide: NotificationService, useValue: { success: vi.fn() } },
      ],
    });
    const log = vi.spyOn(console, 'log').mockImplementation(() => {});
    const page = TestBed.runInInjectionContext(() => new Login());

    page.googleLogin('google-id-token');

    expect(navigation.goto).toHaveBeenCalledWith(APP_ROUTES.twoFactorVerify, { returnUrl: '/trips' });
    expect(auth.getUser).not.toHaveBeenCalled();
    expect(log, 'sign-in data must not reach the console').not.toHaveBeenCalled();
    log.mockRestore();
  });
});
