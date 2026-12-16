import { Type } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { vi } from 'vitest';
import { API_CONFIG } from '@/core/api/api.config';
import { User } from '@/core/auth/auth.models';
import { AuthService } from '@/core/auth/auth.service';
import { authErrorInterceptor, crsfHeaderInterceptor } from '@/core/interceptors/auth.interceptor';
import { LanguageService } from '@/core/services/language.service';
import { NavigationService } from '@/core/services/navigation.service';
import { NotificationService } from '@/core/services/notification.service';
import { ChangeEmailForm } from './components/change-email/change-email';
import { ChangePasswordForm } from './components/change-password/change-password';
import { DeleteAccountForm } from './components/delete-account/delete-account';
import { TwoFactorSettingsComponent } from './components/two-factor-settings/two-factor-settings';

const user = {
  id: '1', displayName: 'Alice', email: 'alice@example.com', roles: ['USER'], hasPassword: true,
} as unknown as User;
const wrongPassword = { status: 401, code: 'WRONG_PASSWORD', message: 'Incorrect password.' };

/** These run against the real AuthService and interceptors, so they check what is sent to the API. */
describe('account forms', () => {
  let http: HttpTestingController;
  let auth: AuthService;
  const navigation = { goHome: vi.fn() };
  const notification = { success: vi.fn() };

  function open<T>(component: Type<T>, currentUser: User = user) {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [TranslocoTestingModule.forRoot({ langs: { en: {} }, translocoConfig: { availableLangs: ['en'], defaultLang: 'en' } })],
      providers: [
        provideHttpClient(withInterceptors([authErrorInterceptor, crsfHeaderInterceptor])),
        provideHttpClientTesting(),
        { provide: NavigationService, useValue: navigation },
        { provide: NotificationService, useValue: notification },
        { provide: LanguageService, useValue: { locale: () => 'en', languages: [] } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    auth.setCurrentUser(currentUser);
    const fixture = TestBed.createComponent(component);
    fixture.detectChanges();
    return fixture;
  }

  function expectCall(method: string, route: string) {
    http.expectOne((request) => request.url.endsWith(API_CONFIG.AUTH.CSRF)).flush({ token: 'csrf' });
    return http.expectOne((request) => request.method === method && request.url.endsWith(route));
  }

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('sends the new email under the name the API reads, then reloads the user', () => {
    const fixture = open(ChangeEmailForm);
    fixture.componentInstance.form.setValue({ email: 'new@example.com', password: 'secret-pass' });
    fixture.componentInstance.changeEmail();

    const request = expectCall('PATCH', API_CONFIG.USERS.CHANGE_EMAIL);
    expect(request.request.body).toEqual({ email: 'new@example.com', currentPassword: 'secret-pass' });
    request.flush({});
    http.expectOne((r) => r.url.endsWith(API_CONFIG.USERS.ME)).flush({ ...user, email: 'new@example.com' });

    expect(auth.currentUser()?.email).toBe('new@example.com');
  });

  it('sends the password under the name the API reads when deleting the account', () => {
    const fixture = open(DeleteAccountForm);
    fixture.componentInstance.form.setValue({ password: 'secret-pass' });
    fixture.componentInstance.deleteAccount();

    const request = expectCall('DELETE', API_CONFIG.USERS.ME);
    expect(request.request.body).toEqual({ password: 'secret-pass' });
    request.flush(null);

    expect(auth.currentUser()).toBeNull();
    expect(navigation.goHome).toHaveBeenCalledOnce();
  });

  it('lets a Google-only account be deleted without asking for a password it does not have', () => {
    const fixture = open(DeleteAccountForm, { ...user, hasPassword: false });
    expect(fixture.nativeElement.querySelector('input[type=password]')).toBeNull();

    fixture.componentInstance.deleteAccount();
    expectCall('DELETE', API_CONFIG.USERS.ME).flush(null);
    expect(auth.currentUser()).toBeNull();
  });

  it.each([
    ['the code is refused', 400, { code: 'INVALID_TWO_FACTOR_CODE' }, 'auth.errors.twoFactorInvalidCode'],
    ['the error code is unknown', 500, { code: 'SOMETHING_NEW' }, 'auth.errors.unknownError'],
    ['the proxy answers without a JSON body', 502, 'Bad Gateway', 'auth.errors.unknownError'],
  ])('shows an error on the two-factor settings when %s', (_case, status, body, message) => {
    const fixture = open(TwoFactorSettingsComponent);
    fixture.componentInstance.startSetup();
    expectCall('POST', API_CONFIG.AUTH.TWO_FACTOR_SETUP).flush(body, { status, statusText: 'Error' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role=alert]')?.textContent).toContain(message);
  });

  it('turns two-factor off with the code alone for a Google-only account', () => {
    const fixture = open(TwoFactorSettingsComponent, { ...user, hasPassword: false, twoFactorEnabled: true });
    fixture.componentInstance.openDisable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('input[type=password]')).toBeNull();

    fixture.componentInstance.disableForm.patchValue({ code: '123456', confirmed: true });
    fixture.componentInstance.disableTwoFactor();
    const request = expectCall('POST', API_CONFIG.AUTH.TWO_FACTOR_DISABLE);
    expect(request.request.body.code).toBe('123456');
    request.flush(null);
    http.expectOne((r) => r.url.endsWith(API_CONFIG.USERS.ME)).flush({ ...user, hasPassword: false });

    expect(auth.currentUser()?.twoFactorEnabled).toBeFalsy();
  });

  it.each([
    ['change email', () => {
      const fixture = open(ChangeEmailForm);
      fixture.componentInstance.form.setValue({ email: 'new@example.com', password: 'wrong' });
      fixture.componentInstance.changeEmail();
      return { fixture, request: expectCall('PATCH', API_CONFIG.USERS.CHANGE_EMAIL) };
    }],
    ['change password', () => {
      const fixture = open(ChangePasswordForm);
      fixture.componentInstance.form.setValue({ currentPassword: 'wrong', newPassword: 'Password2', confirmPassword: 'Password2' });
      fixture.componentInstance.changePassword();
      return { fixture, request: expectCall('PATCH', API_CONFIG.USERS.CHANGE_PASSWORD) };
    }],
    ['delete account', () => {
      const fixture = open(DeleteAccountForm);
      fixture.componentInstance.form.setValue({ password: 'wrong' });
      fixture.componentInstance.deleteAccount();
      return { fixture, request: expectCall('DELETE', API_CONFIG.USERS.ME) };
    }],
  ])('%s: a wrong password shows an error and keeps the user signed in', (_name, submit) => {
    const { fixture, request } = submit();
    request.flush(wrongPassword, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(auth.authState()).toBe('authenticated');
    expect(fixture.nativeElement.querySelector('[role=alert]')?.textContent).toContain('auth.errors.wrongPassword');
    expect(fixture.componentInstance.form.enabled).toBe(true);
  });
});
