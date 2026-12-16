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

  it("shows Google's button as soon as the page opens", async () => {
    google.initialize.mockResolvedValue(undefined);
    const fixture = render();
    await fixture.whenStable();

    expect(google.initialize).toHaveBeenCalledTimes(1);
    expect(google.renderButton).toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[role=alert]')).toBeNull();
  });

  it('explains a failed load', async () => {
    google.initialize.mockRejectedValue(new Error('blocked'));
    const fixture = render();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role=alert]')).not.toBeNull();
  });
});
