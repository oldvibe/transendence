import { HttpErrorResponse } from '@angular/common/http';
import { ApplicationRef, CUSTOM_ELEMENTS_SCHEMA, ChangeDetectorRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Subject, of } from 'rxjs';
import { vi } from 'vitest';
import { APP_ROUTES } from '@/app-routes';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';
import { NotificationService } from '@/core/services/notification.service';
import { translocoTesting } from '@/testing/transloco-testing';
import { GoogleAuthButton } from '../../components/google-auth-button/google-auth-button';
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

describe('Login button after the server answers', () => {
  async function openLogin() {
    const answers: Subject<unknown>[] = [];
    const auth = {
      login: () => {
        const answer = new Subject<unknown>();
        answers.push(answer);
        return answer;
      },
      getUser: () => of({ displayName: 'Sara' }),
      setCurrentUser: vi.fn(),
      readLogoutReason: () => null,
    };
    // `goto` does nothing: the form stays on screen, as it does while the next page downloads.
    const navigation = {
      goto: vi.fn(),
      to: () => '/register',
      readReturnUrl: () => '/',
      removeQureryParam: vi.fn(),
    };
    TestBed.configureTestingModule({
      imports: [Login, translocoTesting()],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: auth },
        { provide: NavigationService, useValue: navigation },
        { provide: NotificationService, useValue: { success: vi.fn(), info: vi.fn() } },
      ],
    });
    TestBed.overrideComponent(Login, {
      remove: { imports: [GoogleAuthButton] },
      add: { schemas: [CUSTOM_ELEMENTS_SCHEMA] },
    });
    const fixture = TestBed.createComponent(Login);
    await fixture.whenStable();
    const root = fixture.nativeElement as HTMLElement;
    const submit = async () => {
      fixture.componentInstance.form.setValue({ email: 'sara@example.com', password: 'secret-123' });
      root.querySelector('form')!.dispatchEvent(new Event('submit'));
      await fixture.whenStable();
    };
    return { fixture, answers, submit, button: () => root.querySelector<HTMLButtonElement>('button[type=submit]')! };
  }

  it('can be used again when the same error comes back twice', async () => {
    const { fixture, answers, submit, button } = await openLogin();

    for (const attempt of [0, 1]) {
      await submit();
      expect(button().disabled).toBe(true);
      answers[attempt].error(new HttpErrorResponse({ status: 401, error: { code: 'INVALID_CREDENTIALS' } }));
      await fixture.whenStable();
      expect(button().disabled, `attempt ${attempt + 1}`).toBe(false);
      expect(fixture.componentInstance.form.enabled, 'the fields can be edited again').toBe(true);
    }
  });

  it('stops showing progress after a successful sign-in without a change detection error', async () => {
    const { fixture, answers, submit, button } = await openLogin();

    await submit();
    answers[0].next({});
    await fixture.whenStable();

    expect(button().getAttribute('aria-busy')).toBe('false');
    expect(() => TestBed.inject(ApplicationRef).tick()).not.toThrow();
  });
});
