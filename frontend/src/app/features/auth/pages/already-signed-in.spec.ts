import { translocoTesting } from '@/testing/transloco-testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { signal } from '@angular/core';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { AlreadySignedIn } from './already-signed-in';

describe('AlreadySignedIn', () => {
  let fixture: ComponentFixture<AlreadySignedIn>;
  const navigateByUrl = vi.fn();
  const createUrlTree = vi.fn(() => ({ path: '/' }));
  const parsedUrl = { path: '/trips' };
  const parseUrl = vi.fn(() => parsedUrl);

  beforeEach(async () => {
    navigateByUrl.mockReset();
    createUrlTree.mockClear();
    parseUrl.mockClear();

    await TestBed.configureTestingModule({
      imports: [AlreadySignedIn, translocoTesting()],
      providers: [
        {
          provide: AuthService,
          useValue: {
            currentUser: signal({ id: '1', role: 'USER', displayName: 'Sam' }),
          },
        },
        {
          provide: Router,
          useValue: { navigateByUrl, createUrlTree, parseUrl },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: {
                get: (key: string) => key === 'returnUrl' ? '/trips' : null,
              },
            },
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AlreadySignedIn);
    fixture.detectChanges();
  });

  it('shows the signed-in user name', () => {
    expect(fixture.nativeElement.textContent).toContain('You are already signed in as Sam.');
  });

  it('continues to the requested internal return URL', () => {
    fixture.nativeElement.querySelector('button').click();

    expect(parseUrl).toHaveBeenCalledWith('/trips');
    expect(navigateByUrl).toHaveBeenCalledWith(parsedUrl);
  });
});
