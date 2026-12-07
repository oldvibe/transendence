import { TestBed } from '@angular/core/testing';
import { PLATFORM_ID } from '@angular/core';
import { vi } from 'vitest';
import { GoogleIdentityService } from './google-identity.service';

describe('GoogleIdentityService', () => {
  const originalGoogle = window.google;
  const initialize = vi.fn();

  beforeEach(() => {
    initialize.mockClear();
    window.google = {
      accounts: {
        id: {
          initialize,
          renderButton: vi.fn(),
        },
      },
    };

    TestBed.configureTestingModule({
      providers: [{ provide: PLATFORM_ID, useValue: 'browser' }],
    });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.restoreAllMocks();
    if (originalGoogle) {
      window.google = originalGoogle;
    } else {
      delete window.google;
    }
  });

  it('initializes Google Identity Services once for the service instance', async () => {
    const service = TestBed.inject(GoogleIdentityService);

    await Promise.all([service.initialize(), service.initialize()]);

    expect(initialize).toHaveBeenCalledTimes(1);
  });
});
