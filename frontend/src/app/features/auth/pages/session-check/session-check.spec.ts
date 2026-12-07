import { translocoTesting } from '@/testing/transloco-testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { signal } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { vi } from 'vitest';
import { AuthService, AuthState } from '@/core/auth/auth.service';
import { SessionCheck } from './session-check';

describe('SessionCheck', () => {
  let fixture: ComponentFixture<SessionCheck>;
  let authState: ReturnType<typeof signal<AuthState>>;
  let authState$: BehaviorSubject<AuthState>;
  const retryLoad = vi.fn();
  const navigate = vi.fn();
  const navigateByUrl = vi.fn();
  const createUrlTree = vi.fn(() => ({ path: '/login' }));
  const parseUrl = vi.fn((url: string) => ({ path: url }));

  beforeEach(async () => {
    authState = signal<AuthState>('initializing');
    authState$ = new BehaviorSubject<AuthState>('unverified');
    retryLoad.mockReset();
    navigate.mockReset();
    navigateByUrl.mockReset();
    createUrlTree.mockClear();
    parseUrl.mockClear();

    await TestBed.configureTestingModule({
      imports: [SessionCheck, translocoTesting()],
      providers: [
        {
          provide: AuthService,
          useValue: {
            authState,
            authState$: authState$.asObservable(),
            retryLoad,
          },
        },
        {
          provide: Router,
          useValue: { navigate, navigateByUrl, createUrlTree, parseUrl },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: {
                get: (key: string) => key === 'returnUrl' ? '/trip?from=session-check' : null,
              },
            },
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SessionCheck);
  });

  it('renders nothing while authentication is initializing', () => {
    authState.set('initializing');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent.trim()).toBe('');
  });

  it('explains an unverified session without claiming the user was signed out', () => {
    authState.set('unverified');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('could not be verified');
    expect(fixture.nativeElement.textContent).toContain('have not been signed out');
    expect(fixture.nativeElement.querySelector('button').textContent.trim()).toBe('Retry');
  });

  it('shows retry progress and feedback when the retry remains unverified', () => {
    authState.set('unverified');
    fixture.detectChanges();

    fixture.nativeElement.querySelector('button').click();
    fixture.detectChanges();

    expect(retryLoad).toHaveBeenCalledOnce();
    expect(fixture.nativeElement.querySelector('button').disabled).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Retrying...');

    authState$.next('unverified');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('button').disabled).toBe(false);
    expect(fixture.nativeElement.textContent).toContain("Still can't reach the server");
  });

  it('rerenders as authenticated and continues to the original destination', () => {
    authState.set('unverified');
    fixture.detectChanges();
    fixture.nativeElement.querySelector('button').click();

    authState.set('authenticated');
    authState$.next('authenticated');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('session has been confirmed');
    fixture.nativeElement.querySelector('button').click();
    expect(parseUrl).toHaveBeenCalledWith('/trip?from=session-check');
    expect(navigateByUrl).toHaveBeenCalledWith({ path: '/trip?from=session-check' });
  });

  it('offers sign-in with the original destination when the session is dead', () => {
    authState.set('unauthenticated');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('session has ended');
    fixture.nativeElement.querySelector('button').click();

    expect(createUrlTree).toHaveBeenCalledWith(['/login'], {
      queryParams: { returnUrl: '/trip?from=session-check', reason: 'SESSION_CHECK' },
    });
    expect(navigateByUrl).toHaveBeenCalledWith({ path: '/login' });
  });
});
