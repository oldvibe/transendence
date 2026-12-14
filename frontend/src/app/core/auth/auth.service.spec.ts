import { TestBed } from '@angular/core/testing';
import { HttpClient, HttpRequest, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { filter } from 'rxjs';
import { AuthService } from './auth.service';
import { CSRF_HEADER_NAME } from './auth.models';
import { authErrorInterceptor } from '@/core/interceptors/auth.interceptor';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { REASONS } from '../utils/url.utils';

/**
 * The backend keeps the session in an HTTP-only cookie, so the frontend never
 * sees a token. The only thing it remembers is the `wasLoggedIn` flag, which
 * decides whether startup asks the API for the current user.
 */
describe('AuthService', () => {
  let http: HttpTestingController;

  function setup(opts: { wasLoggedIn?: boolean } = {}) {
    localStorage.clear();
    if (opts.wasLoggedIn) {
      localStorage.setItem('wasLoggedIn', 'true');
    }
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authErrorInterceptor])),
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
  const me = at(API_CONFIG.USERS.ME);
  const url = (path: string) => `${API_CONFIG.BASE_URL}${path}`;
  const unauthorized = { status: 401, statusText: 'Unauthorized' };
  const serverError = { status: 500, statusText: 'Server Error' };
  const user = { id: '1', email: 'a@b.c', displayName: 'fan', roles: ['USER'] };

  afterEach(() => http.verify());

  // ── Startup ───────────────────────────────────────────────────────────

  it('never logged in: unauthenticated and sends nothing', () => {
    const auth = setup();
    auth.init();
    expect(auth.authState()).toBe('unauthenticated');
    http.expectNone(me);
  });

  it('was logged in + 200: authenticated with the user loaded', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    expect(auth.authState()).toBe('initializing');
    http.expectOne(me).flush(user);
    expect(auth.authState()).toBe('authenticated');
    expect(auth.currentUser()?.email).toBe('a@b.c');
  });

  it('was logged in + 401: session expired, unauthenticated, flag cleared', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush('', unauthorized);
    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.readLogoutReason()).toBe(REASONS.SESSION_EXPIRED);
    expect(localStorage.getItem('wasLoggedIn')).toBeNull();
  });

  it('was logged in + 500: unverified, never unauthenticated', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush('', serverError);
    expect(auth.authState()).toBe('unverified');
    expect(localStorage.getItem('wasLoggedIn')).toBe('true');
  });

  it('retry after an unverified load reloads the user', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush('', serverError);

    auth.retryLoad();
    http.expectOne(me).flush(user);
    expect(auth.authState()).toBe('authenticated');
  });

  it('retry while a load is already in flight does nothing', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    auth.retryLoad(); // state is still "initializing"
    http.expectOne(me).flush(user); // expectOne fails if retry sent a second request
    expect(auth.authState()).toBe('authenticated');
  });

  // ── 401 handling (authErrorInterceptor) ───────────────────────────────

  it('401 on a protected endpoint ends the session', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush(user);

    TestBed.inject(HttpClient).get(url('/trips')).subscribe({ error: () => {} });
    http.expectOne(at('/trips')).flush('', unauthorized);

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.currentUser()).toBeNull();
    expect(auth.readLogoutReason()).toBe(REASONS.SESSION_EXPIRED);
  });

  it('401 on login (public endpoint) does not end a session', () => {
    const auth = setup();
    auth.init();
    auth.login({ email: 'a@b.c', password: 'wrong' }).subscribe({ error: () => {} });
    http.expectOne(at(API_CONFIG.AUTH.LOGIN)).flush('', unauthorized);

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.readLogoutReason()).toBeFalsy();
  });

  // ── Register, login, logout ───────────────────────────────────────────

  it('register fetches a CSRF token first and sends it with the request', () => {
    const auth = setup();
    const body = { email: 'a@b.c', password: 'Str0ng!Passw0rd', displayName: 'fan', termsAccepted: true };
    auth.register(body).subscribe();

    http.expectOne(at(API_CONFIG.AUTH.CSRF)).flush({ token: 'csrf-1' });
    const request = http.expectOne(at(API_CONFIG.AUTH.REGISTER));
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-1');
    expect(request.request.body).toEqual(body);
    request.flush({ id: '1', email: 'a@b.c', displayName: 'fan' });
  });

  it('login then loading the user flips the state to authenticated with the user set', () => {
    const auth = setup();
    auth.init();
    const seen: boolean[] = [];
    auth.authState$
      .pipe(filter((s) => s === 'authenticated'))
      .subscribe(() => seen.push(!!auth.currentUser()));

    auth.login({ email: 'a@b.c', password: 'secret' }).subscribe(() => auth.loadCurrentUser().subscribe());
    const request = http.expectOne(at(API_CONFIG.AUTH.LOGIN));
    expect(request.request.body).toEqual({ email: 'a@b.c', password: 'secret' });
    request.flush({});
    http.expectOne(me).flush(user);

    expect(seen).toEqual([true]);
    expect(localStorage.getItem('wasLoggedIn')).toBe('true');
  });

  it('Google login sends the ID token to the backend', () => {
    const auth = setup();
    auth.googleLogin({ idToken: 'google-id-token' }).subscribe();

    const request = http.expectOne(at(API_CONFIG.AUTH.GOOGLE));
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ idToken: 'google-id-token' });
    request.flush({});
  });

  it('logout clears the user, the state and the flag, with no logout reason', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush(user);

    auth.logout();
    http.expectOne(at(API_CONFIG.AUTH.LOGOUT)).flush(null, { status: 204, statusText: 'No Content' });

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.currentUser()).toBeNull();
    expect(localStorage.getItem('wasLoggedIn')).toBeNull();
    expect(auth.readLogoutReason()).toBeFalsy();
  });

  it('logout clears the session even when the request fails', () => {
    const auth = setup({ wasLoggedIn: true });
    auth.init();
    http.expectOne(me).flush(user);

    auth.logout();
    http.expectOne(at(API_CONFIG.AUTH.LOGOUT)).flush('', serverError);

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.currentUser()).toBeNull();
  });

  // ── Account endpoints ─────────────────────────────────────────────────

  it('sends two-factor setup with the current language and no request body', () => {
    const auth = setup();
    auth.setupTwoFactor().subscribe();

    const request = http.expectOne(url(API_CONFIG.AUTH.TWO_FACTOR_SETUP));
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    expect(request.request.headers.get('Accept-Language')).toBe('en-US');
    request.flush({ secret: 'test-secret', otpauthUri: 'otpauth://totp/test' });
  });

  it('uploads the current user avatar as multipart form data', () => {
    const auth = setup();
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

  it('removes the current user avatar', () => {
    const auth = setup();
    auth.removeCurrentUserAvatar().subscribe();

    const request = http.expectOne(at(API_CONFIG.USERS.AVATAR));
    expect(request.request.method).toBe('DELETE');
    request.flush({});
  });

  it('deletes the account with the password in the request body', () => {
    const auth = setup();
    auth.deleteUser({ currentPassword: 'secret' }).subscribe();

    const request = http.expectOne(me);
    expect(request.request.method).toBe('DELETE');
    expect(request.request.body).toEqual({ currentPassword: 'secret' });
    request.flush(null);
  });
});
