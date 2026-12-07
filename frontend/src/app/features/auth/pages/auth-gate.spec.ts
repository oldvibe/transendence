import { translocoTesting } from '@/testing/transloco-testing';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthGate } from './auth-gate';
import { AuthService } from '@/core/auth/auth.service';

@Component({
  imports: [AuthGate],
  template: `
    <app-auth-gate>
      <span data-testid="login-content">Login form</span>
    </app-auth-gate>
  `,
})
class TestHost {}

describe('AuthGate', () => {
  let fixture: ComponentFixture<TestHost>;
  const authState = signal<'authenticated' | 'unauthenticated'>('unauthenticated');
  const currentUser = signal({ id: '1', role: 'USER', displayName: 'Sam' });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHost, translocoTesting()],
      providers: [
        {
          provide: AuthService,
          useValue: { authState, currentUser },
        },
        {
          provide: Router,
          useValue: {},
        },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: { get: () => null } } },
        },
      ],
    }).compileComponents();
  });

  it('renders the projected auth content when the user is not authenticated', () => {
    authState.set('unauthenticated');
    fixture = TestBed.createComponent(TestHost);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-testid="login-content"]')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('app-already-signed-in')).toBeNull();
  });

  it('renders the already-signed-in state for an authenticated user', () => {
    authState.set('authenticated');
    fixture = TestBed.createComponent(TestHost);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('app-already-signed-in')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[data-testid="login-content"]')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('You are already signed in as Sam.');
  });
});
