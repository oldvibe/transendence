import { TestBed } from '@angular/core/testing';
import { ErrorHandler } from '@angular/core';
import { Subject } from 'rxjs';
import { vi } from 'vitest';
import { translocoTesting } from '@/testing/transloco-testing';
import { GoogleAuthButton } from './google-auth-button';
import { GoogleIdentityService } from './google-identity.service';

describe('GoogleAuthButton', () => {
  const google = { credentials$: new Subject<string>(), initialize: vi.fn(), renderButton: vi.fn() };

  function render() {
    TestBed.configureTestingModule({
      imports: [GoogleAuthButton, translocoTesting()],
      providers: [
        { provide: GoogleIdentityService, useValue: google },
        { provide: ErrorHandler, useValue: { handleError: vi.fn() } },
      ],
    });
    const fixture = TestBed.createComponent(GoogleAuthButton);
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => vi.clearAllMocks());

  it("loads Google's script only after a click", () => {
    google.initialize.mockResolvedValue(undefined);
    const fixture = render();
    expect(google.initialize).not.toHaveBeenCalled();

    fixture.nativeElement.querySelector('button').click();

    expect(google.initialize).toHaveBeenCalledTimes(1);
  });

  it('explains a failed load and lets the visitor try again', async () => {
    google.initialize.mockRejectedValue(new Error('blocked'));
    const fixture = render();

    fixture.nativeElement.querySelector('button').click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role=alert]')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('button')).not.toBeNull();
  });
});
