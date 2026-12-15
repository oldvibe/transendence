import { describe, expect, it } from 'vitest';
import { API_CONFIG } from './api.config';

describe('API_CONFIG route classification', () => {
  it('classifies versioned public routes and protected API routes correctly', () => {
    expect(API_CONFIG.isApiEndpoint('/api/v1/cities?lang=ar')).toBe(true);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/cities?lang=ar')).toBe(true);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/users/me')).toBe(false);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/community/channels')).toBe(false);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/friends')).toBe(false);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/chat/global/messages')).toBe(false);
    expect(API_CONFIG.isApiEndpoint('/assets/logo.svg')).toBe(false);
  });

  it('matches auth routes when they use the versioned API prefix', () => {
    expect(API_CONFIG.matchesApiRoute('/api/v1/auth/refresh?retry=1', API_CONFIG.AUTH.REFRESH)).toBe(true);
    expect(API_CONFIG.matchesApiRoute('/api/v1/auth/login', API_CONFIG.AUTH.REFRESH)).toBe(false);
  });

  it('keeps Google login and 2FA verification public, but protects 2FA setup', () => {
    expect(API_CONFIG.isPublicEndpoint('/api/v1/auth/google')).toBe(true);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/auth/2fa/verify')).toBe(true);
    expect(API_CONFIG.isPublicEndpoint('/api/v1/auth/2fa/setup')).toBe(false);
  });
});
