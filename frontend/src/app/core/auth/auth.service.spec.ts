import { HttpClient, HttpRequest, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_CONFIG } from '@/core/api/api.config';
import { authErrorInterceptor, crsfHeaderInterceptor } from '@/core/interceptors/auth.interceptor';
import { LanguageService } from '@/core/services/language.service';
import { CSRF_HEADER_NAME, User } from './auth.models';
import { AuthService } from './auth.service';

const unauthorized = { status: 401, statusText: 'Unauthorized' };
const serverError = { status: 500, statusText: 'Server Error' };
const user = { id: '1', displayName: 'Alice', email: 'alice@example.com', roles: ['USER'] } as unknown as User;

/** Matches requests whose path ends with the given API route. */
const at = (route: string) => (request: HttpRequest<unknown>) => request.url.endsWith(route);

describe('AuthService', () => {
  let http: HttpTestingController;

  /** The browser keeps the session cookie; the app only remembers that a session existed. */
  function setup(wasLoggedIn = false): AuthService {
    localStorage.clear();
    if (wasLoggedIn) {
      localStorage.setItem('wasLoggedIn', 'true');
    }
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authErrorInterceptor, crsfHeaderInterceptor])),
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

  /** Answers the CSRF token request that precedes every write. */
  function flushCsrf(): void {
    http.expectOne(at(API_CONFIG.AUTH.CSRF)).flush({ token: 'csrf-1' });
  }

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('starts unauthenticated without a request when nobody was signed in', () => {
    const auth = setup();
    auth.init();
    expect(auth.authState()).toBe('unauthenticated');
  });

  it('restores the session of a user who was signed in', () => {
    const auth = setup(true);
    auth.init();
    expect(auth.authState()).toBe('initializing');

    http.expectOne(at(API_CONFIG.USERS.ME)).flush(user);

    expect(auth.authState()).toBe('authenticated');
    expect(auth.currentUser()).toEqual(user);
  });

  it('becomes unauthenticated when the saved session has expired', () => {
    const auth = setup(true);
    auth.init();
    http.expectOne(at(API_CONFIG.USERS.ME)).flush('', unauthorized);

    expect(auth.authState()).toBe('unauthenticated');
    expect(localStorage.getItem('wasLoggedIn')).toBeNull();
  });

  it('is unverified after a server error, and a retry can recover', () => {
    const auth = setup(true);
    auth.init();
    http.expectOne(at(API_CONFIG.USERS.ME)).flush('', serverError);
    expect(auth.authState()).toBe('unverified');

    auth.retryLoad();
    http.expectOne(at(API_CONFIG.USERS.ME)).flush(user);
    expect(auth.authState()).toBe('authenticated');
  });

  it('sends the CSRF token with login and stores no credentials', () => {
    const auth = setup();
    auth.login({ email: 'alice@example.com', password: 'secret-password' }).subscribe();
    flushCsrf();

    const request = http.expectOne(at(API_CONFIG.AUTH.LOGIN));
    expect(request.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-1');
    request.flush({});

    expect(JSON.stringify({ ...localStorage })).not.toContain('secret-password');
  });

  it('exchanges the Google ID token without storing it', () => {
    const auth = setup();
    auth.googleLogin({ idToken: 'google-id-token' }).subscribe();
    flushCsrf();

    const request = http.expectOne(at(API_CONFIG.AUTH.GOOGLE));
    expect(request.request.body).toEqual({ idToken: 'google-id-token' });
    request.flush({});

    expect(JSON.stringify({ ...localStorage })).not.toContain('google-id-token');
  });

  it('clears the user on logout, even when the server call fails', () => {
    const auth = setup();
    auth.setCurrentUser(user);

    auth.logout();
    flushCsrf();
    http.expectOne(at(API_CONFIG.AUTH.LOGOUT)).flush('', serverError);

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.currentUser()).toBeNull();
  });

  it('ends the session when a protected request answers 401', () => {
    const auth = setup();
    auth.setCurrentUser(user);

    TestBed.inject(HttpClient).get(`${API_CONFIG.BASE_URL}${API_CONFIG.TRIPS}`).subscribe({ error: () => {} });
    http.expectOne(at(API_CONFIG.TRIPS)).flush('', unauthorized);

    expect(auth.authState()).toBe('unauthenticated');
    expect(auth.currentUser()).toBeNull();
  });

  it('remembers why the session ended', () => {
    const auth = setup(true);
    auth.init();
    http.expectOne(at(API_CONFIG.USERS.ME)).flush('', unauthorized);

    expect(auth.readLogoutReason()).toBe('SESSION_EXPIRED');
  });

  it('keeps the session when a public request answers 401', () => {
    const auth = setup();
    auth.setCurrentUser(user);

    TestBed.inject(HttpClient).get(`${API_CONFIG.BASE_URL}${API_CONFIG.CITIES}`).subscribe({ error: () => {} });
    http.expectOne(at(API_CONFIG.CITIES)).flush('', unauthorized);

    expect(auth.authState()).toBe('authenticated');
  });

  it('starts two-factor setup in the current language', () => {
    const auth = setup();
    auth.setupTwoFactor().subscribe();
    flushCsrf();

    const request = http.expectOne(at(API_CONFIG.AUTH.TWO_FACTOR_SETUP));
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Accept-Language')).toBe('en-US');
    request.flush({ secret: 'test-secret', otpauthUri: 'otpauth://totp/test' });
  });

  it('uploads the avatar as multipart form data and can remove it', () => {
    const auth = setup();
    const file = new File(['image'], 'avatar.png', { type: 'image/png' });
    auth.uploadCurrentUserAvatar(file).subscribe();
    flushCsrf();
    const upload = http.expectOne(at(API_CONFIG.USERS.AVATAR));
    expect((upload.request.body as FormData).get('file')).toBe(file);
    upload.flush(null);

    auth.removeCurrentUserAvatar().subscribe();
    flushCsrf();
    const removal = http.expectOne(at(API_CONFIG.USERS.AVATAR));
    expect(removal.request.method).toBe('DELETE');
    removal.flush(null);
  });
});
