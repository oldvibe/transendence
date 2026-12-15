import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';
import { translocoTesting } from '@/testing/transloco-testing';
import { TwoFactorVerify } from './two-factor-verify';

describe('TwoFactorVerify', () => {
  const auth = { verifyTwoFactorCode: vi.fn(), loadCurrentUser: vi.fn() };
  const navigation = { continueAfterAuth: vi.fn() };

  /** Renders the page, types a code and submits the form. */
  function submit(code: string) {
    TestBed.configureTestingModule({
      imports: [TwoFactorVerify, translocoTesting()],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: NavigationService, useValue: navigation },
      ],
    });
    const fixture = TestBed.createComponent(TwoFactorVerify);
    fixture.detectChanges();
    const input = fixture.nativeElement.querySelector('input') as HTMLInputElement;
    input.value = code;
    input.dispatchEvent(new Event('input'));
    fixture.componentInstance.verify();
    return fixture.componentInstance;
  }

  beforeEach(() => {
    vi.clearAllMocks();
    auth.verifyTwoFactorCode.mockReturnValue(of(undefined));
    auth.loadCurrentUser.mockReturnValue(of({}));
  });

  it.each(['123456', 'ABCDE-12345'])('signs the user in with %s', (code) => {
    submit(code);

    expect(auth.verifyTwoFactorCode).toHaveBeenCalledWith({ code });
    expect(auth.loadCurrentUser).toHaveBeenCalled();
    expect(navigation.continueAfterAuth).toHaveBeenCalled();
  });

  it('does not send a malformed code', () => {
    submit('12');
    expect(auth.verifyTwoFactorCode).not.toHaveBeenCalled();
  });

  it('shows a translated message for a wrong code', () => {
    auth.verifyTwoFactorCode.mockReturnValue(
      throwError(() => new HttpErrorResponse({
        status: 400,
        error: { code: 'INVALID_TWO_FACTOR_CODE', message: 'technical' },
      })),
    );

    const page = submit('000000');

    expect(page.serverError()).toBe('2FA verification or recovery code is invalid.');
    expect(navigation.continueAfterAuth).not.toHaveBeenCalled();
  });
});
