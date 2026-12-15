import { TestBed } from '@angular/core/testing';
import { HttpClient, HttpRequest, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { vi } from 'vitest';
import { AuthService } from './auth.service';
import { authInterceptor } from '../interceptors/auth.interceptor';
import { authErrorInterceptor } from '@/core/interceptors/auth.interceptor';
import { API_CONFIG } from '@/core/api/api.config';
import { filter } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';


describe('AuthService', () => {
  let http: HttpTestingController;
function setup(opts: { token?: string } = {}) {
  localStorage.clear();
  if (opts.token) {
    localStorage.setItem('tokenStorage', JSON.stringify({ accessToken: opts.token, refreshToken: 'r1' }));
  }
  TestBed.resetTestingModule();
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(withInterceptors([authErrorInterceptor, authInterceptor])),
      provideHttpClientTesting(),
      {
        provide: LanguageService,
        useValue: { locale: () => 'en', languages: [{ code: 'en', region: 'US' }] },
      },
    ],
  });
  http = TestBed.inject(HttpTestingController);
  return TestBed.inject(AuthService);
}

const at = (suffix: string) => (r: HttpRequest<unknown>) => r.url.endsWith(suffix);
const me = at('/users/me');
const refresh = at('/auth/refresh');
const loginReq = at('/auth/login');
const logoutReq = at('/auth/logout');
const isMe = (r: HttpRequest<unknown>) => r.url.includes('/users/me');
const meUrl = `${API_CONFIG.BASE_URL}${API_CONFIG.USERS.ME}`;

const unauthorized = { status: 401, statusText: 'Unauthorized' };
const serverError = { status: 500, statusText: 'Server Error' };
const tokens = (n: number) => ({ accessToken: `a${n}`, refreshToken: `r${n}`, expiresIn: 900 });
const user = { id: '1', role: 'USER' };

// replays and refresh results are delivered asynchronously; do not remove
const flushAsync = () => new Promise<void>((resolve) => setTimeout(resolve));  

  afterEach(() => {
    vi.useRealTimers();
    http.verify();
  });

  it('no token: unauthenticated and sends nothing', () => {
    const auth = setup();
    auth.init();
    expect(auth.authState()).toBe('unauthenticated');
    http.expectNone(me);
  });

  it('sends protected two-factor setup with the current language and no request body', () => {
    const auth = setup({ token: 'a1' });
    auth.setupTwoFactor().subscribe();

    const request = http.expectOne(`${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.TWO_FACTOR_SETUP}`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    expect(request.request.headers.get('Accept-Language')).toBe('en-US');
    expect(request.request.headers.get('Authorization')).toBe('Bearer a1');
    request.flush({ secret: 'test-secret', otpauthUri: 'otpauth://totp/test' });
  });

  it('uploads the current user avatar as multipart form data', () => {
    const auth = setup({ token: 'a1' });
    const file = new File(['image'], 'avatar.png', { type: 'image/png' });
    auth.uploadCurrentUserAvatar(file).subscribe();

    const request = http.expectOne(at(API_CONFIG.USERS.AVATAR));
    expect(request.request.method).toBe('POST');
    const body = request.request.body;
    expect(body).toBeInstanceOf(FormData);
    if (!(body instanceof FormData)) {
      throw new Error('Expected avatar upload body to be FormData');
    }
    expect(body.get('file')).toBe(file);
    request.flush({});
  });

  it('removes the current user avatar through the users service endpoint', () => {
    const auth = setup({ token: 'a1' });
    auth.removeCurrentUserAvatar().subscribe();

    const request = http.expectOne(at(API_CONFIG.USERS.AVATAR));
    expect(request.request.method).toBe('DELETE');
    request.flush({});
  });

  it('token + 200: authenticated with the user loaded', () => {
    const auth = setup({ token: 'a1' });
    auth.init();
    expect(auth.authState()).toBe('initializing');
    http.expectOne(me).flush({ id: '1', role: 'USER' });
    expect(auth.authState()).toBe('authenticated');
    expect(auth.currentUser()).toBeTruthy();
  });

  it('500 on load: unverified right away, never unauthenticated', () => {
    const auth = setup({ token: 'a1' });
    auth.init();
    http.expectOne(me).flush('', { status: 500, statusText: 'Server Error' });
    expect(auth.authState()).toBe('unverified');
  });

  it('slow load: unverified at the timeout, then authenticated when it succeeds', () => {
    vi.useFakeTimers();
    const auth = setup({ token: 'a1' });
    auth.init();
    vi.advanceTimersByTime(5000);
    expect(auth.authState()).toBe('unverified');
    http.expectOne(me).flush({ id: '1', role: 'USER' });
    expect(auth.authState()).toBe('authenticated');
  });


 
  it('three concurrent 401s trigger exactly one refresh', async () => {
    const auth = setup({ token: 'a1' });
    const client = TestBed.inject(HttpClient);
    const reqs = [meUrl, meUrl, meUrl];

    reqs.forEach((u) => client.get(u).subscribe());

    const isXyz = (r: HttpRequest<unknown>) => reqs.some((u) => r.url.endsWith(u));
    http.match(isXyz).forEach((req) =>
      req.flush('', { status: 401, statusText: 'Unauthorized' }));

    http.expectOne(refresh).flush({ accessToken: 'a2', refreshToken: 'r2', expiresIn: 900 });
    await Promise.resolve(); // wait for the refresh to complete
    const retries = http.match(isXyz);
    expect(retries.length).toBe(3);

    retries.forEach((req) =>
      expect(req.request.headers.get('Authorization')).toBe('Bearer a2'));
    retries.forEach((req) => req.flush({}));
  });

  // ── Startup with an expired access token ──────────────────────────────

it('401 on load, refresh ok: load replayed with the new token, authenticated', async () => {
  const auth = setup({ token: 'a1' });
  auth.init();
  http.expectOne(me).flush('', unauthorized);
  http.expectOne(refresh).flush(tokens(2));
  await flushAsync();

  const retry = http.expectOne(me);
  expect(retry.request.headers.get('Authorization')).toBe('Bearer a2');
  retry.flush(user);
  expect(auth.authState()).toBe('authenticated');
});

it('401 on load, refresh rejected: unauthenticated, session ended, tokens cleared', async () => {
  const auth = setup({ token: 'a1' });
  auth.init();
  http.expectOne(me).flush('', unauthorized);
  http.expectOne(refresh).flush('', unauthorized);
  await flushAsync();

  expect(auth.authState()).toBe('unauthenticated');
  expect(auth.readLogoutReason()).toBe('session-expired');
  expect(localStorage.getItem('tokenStorage')).toBeNull();
});

// ── Refresh failure paths ─────────────────────────────────────────────

it('refresh rejected: all callers fail together, one refresh, no loop', async () => {
  const auth = setup({ token: 'a1' });
  const client = TestBed.inject(HttpClient);
  const outcomes: string[] = [];
  const endpoints = [meUrl, meUrl, meUrl];

  endpoints.forEach((u) =>
    client.get(u).subscribe({
      next: () => outcomes.push('ok'),
      error: (e) => outcomes.push(`err ${e.status}`),
    }));

  http.match(isMe).forEach((req) => req.flush('', unauthorized));
  http.expectOne(refresh).flush('', unauthorized); // exactly one refresh
  await flushAsync();

  expect(outcomes).toEqual(['err 401', 'err 401', 'err 401']);
  http.expectNone(refresh); // a rejected refresh must not trigger another
  expect(auth.authState()).toBe('unauthenticated');
  expect(auth.readLogoutReason()).toBe('session-expired');
});

it('replayed request that fails again goes to the caller, no second refresh', async () => {
  setup({ token: 'a1' });
  const client = TestBed.inject(HttpClient);
  const outcomes: string[] = [];
  client.get(meUrl).subscribe({
    next: () => outcomes.push('ok'),
    error: (e) => outcomes.push(`err ${e.status}`),
  });

  http.expectOne(isMe).flush('', unauthorized);

  http.expectOne(refresh).flush(tokens(2));
  await flushAsync();

  http.expectOne(isMe).flush('', unauthorized); // the replay fails too
  await flushAsync();

  http.expectNone(refresh);
  expect(outcomes).toEqual(['err 401']);
});

it('late 401 with a stale token: replayed with the current token, no new refresh', async () => {
  setup({ token: 'a1' });
  const client = TestBed.inject(HttpClient);
  client.get(meUrl).subscribe();
  client.get(meUrl).subscribe();

  const [reqA, reqB] = http.match(isMe); // both were sent with a1
  reqA.flush('', unauthorized);
  http.expectOne(refresh).flush(tokens(2));
  await flushAsync();
  http.expectOne(at(API_CONFIG.USERS.ME)).flush({}); // A's replay succeeds

  reqB.flush('', unauthorized); // B's 401 arrives after the refresh finished
  await flushAsync();

  http.expectNone(refresh);
  const retryB = http.expectOne(at(API_CONFIG.USERS.ME));
  expect(retryB.request.headers.get('Authorization')).toBe('Bearer a2');
  retryB.flush({});
});

it('a failed refresh clears the in-flight field: the next refresh sends a new request', () => {
  const auth = setup({ token: 'a1' });

  auth.refresh().subscribe({ error: () => {} });
  http.expectOne(refresh).flush('', serverError);

  auth.refresh().subscribe({ error: () => {} });
  http.expectOne(refresh).flush(tokens(2)); // fails if the old failed handle was reused
});

// ── Timers and retry ──────────────────────────────────────────────────

it('load settles before the timeout: the timer is cancelled', () => {
  vi.useFakeTimers();
  const auth = setup({ token: 'a1' });
  auth.init();
  http.expectOne(me).flush(user);
  vi.advanceTimersByTime(10000);
  expect(auth.authState()).toBe('authenticated');
});

it('retry while a load is already in flight does nothing', () => {
  vi.useFakeTimers();
  const auth = setup({ token: 'a1' });
  auth.init();
  vi.advanceTimersByTime(5000);
  expect(auth.authState()).toBe('unverified');

  auth.retryLoad();
  http.expectOne(me).flush(user); // expectOne fails if retry sent a second request
  expect(auth.authState()).toBe('authenticated');
});

// ── Login and logout ──────────────────────────────────────────────────

it('login success: the user is set before the state flips to authenticated', () => {
  const auth = setup();
  const seen: boolean[] = [];
  auth.authState$
    .pipe(filter((s) => s === 'authenticated'))
    .subscribe(() => seen.push(!!auth.currentUser()));

  auth.login({ email: 'a@b.c', password: 'secret' }).subscribe({
    next: (response) => {
      expect('accessToken' in response).toBe(true);
      if ('accessToken' in response) {
        expect(response.accessToken).toBeTruthy();
        expect(response.refreshToken).toBeTruthy();
      }
      auth.getUser().subscribe(({
        next: (user) => {
          auth.setCurrentUser(user);
          expect(user).toBeTruthy();
        },
        error: (err) => {
          console.error('getUser failed with error:', err);
        }
      }));

    },
    error: (err) => {
      console.error('Login failed with error:', err);
    }
  });

  http.expectOne(loginReq).flush(tokens(1));
  http.expectOne(me).flush(user);

  expect(seen).toEqual([true]);
});

it('Google login exchanges the ID token and stores only a completed session', () => {
  const auth = setup();
  auth.googleLogin({ idToken: 'google-id-token' }).subscribe();

  const request = http.expectOne(at('/auth/google'));
  expect(request.request.method).toBe('POST');
  expect(request.request.body).toEqual({ idToken: 'google-id-token' });
  request.flush(tokens(1));

  expect(JSON.parse(localStorage.getItem('tokenStorage') ?? '{}')).toEqual({
    accessToken: 'a1',
    refreshToken: 'r1',
  });
});

it('Google login challenge does not store a session or the pending challenge token', () => {
  const auth = setup();
  auth.googleLogin({ idToken: 'google-id-token' }).subscribe();

  http.expectOne(at('/auth/google')).flush({
    twoFactorRequired: true,
    twoFactorToken: 'pending-token',
  });

  expect(localStorage.getItem('tokenStorage')).toBeNull();
});

it('login failure: stays unauthenticated with no readLogoutReason', () => {
  const auth = setup();
  auth.login({ email: 'a@b.c', password: 'wrong' }).subscribe({ error: () => {
    auth.clearSession();
  } });
  http.expectOne(loginReq).flush('', unauthorized);

  expect(auth.authState()).toBe('unauthenticated');
  expect(auth.readLogoutReason()).toBeFalsy();
});

it('logout: clears tokens, user and state together, with no readLogoutReason', () => {
  const auth = setup({ token: 'a1' });
  auth.init();
  http.expectOne(me).flush(user);

  auth.logout();
  http.match(logoutReq).forEach((req) => req.flush(null, { status: 204, statusText: 'No Content' }));

  expect(auth.authState()).toBe('unauthenticated');
  expect(auth.currentUser()).toBeNull();
  expect(localStorage.getItem('tokenStorage')).toBeNull();
  expect(auth.readLogoutReason()).toBeFalsy();
});
});
