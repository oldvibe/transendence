/**
 * Unit and route-guard tests for the Admin page (`/admin`).
 *
 * Uses `HttpTestingController` to intercept HTTP calls and return fake backend
 * responses without needing a live server.
 */

import { Dialog } from '@angular/cdk/dialog';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { BehaviorSubject, filter, of, take } from 'rxjs';
import { vi } from 'vitest';
import { routes } from '@/app.routes';
import { AuthService, AuthState } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { AdminUser, ModerationItem } from '../../models/admin.model';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { Admin } from './admin';

describe('admin page', () => {
  let http: HttpTestingController;

  const sampleUsers: AdminUser[] = [
    {
      id: 'admin-1',
      email: 'alice@example.com',
      displayName: 'Alice Atlas',
      image: null,
      anonymous: false,
      hasPassword: true,
      googleLinked: false,
      twoFactorEnabled: true,
      enabled: true,
      roles: ['ADMIN', 'USER'],
    },
    {
      id: 'user-2',
      email: 'bob@example.com',
      displayName: 'Bob Match',
      image: null,
      anonymous: false,
      hasPassword: true,
      googleLinked: false,
      twoFactorEnabled: false,
      enabled: true,
      roles: ['USER'],
    },
  ];

  const sampleModeration: ModerationItem[] = [
    {
      id: 'trip-1',
      type: 'TRIP',
      title: 'Casablanca Weekend',
      content: 'Visit Hassan II Mosque',
      authorId: 'user-2',
      authorName: 'Bob Match',
      createdAt: '2026-12-01T10:00:00Z',
      hiddenAt: null,
    },
  ];

  function render(initialLocale: 'en' | 'fr' | 'ar' = 'en'): {
    fixture: ComponentFixture<Admin>;
    locale: ReturnType<typeof signal<'en' | 'fr' | 'ar'>>;
  } {
    const locale = signal<'en' | 'fr' | 'ar'>(initialLocale);

    TestBed.configureTestingModule({
      imports: [Admin, translocoTesting()],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthService,
          useValue: { currentUser: signal(sampleUsers[0]) },
        },
        {
          provide: LanguageService,
          useValue: {
            locale,
            languages: [
              { code: 'en', region: 'US' },
              { code: 'fr', region: 'FR' },
              { code: 'ar', region: 'MA' },
            ],
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Admin);
    fixture.detectChanges();
    return { fixture, locale };
  }

  function flushInitialPage(users = sampleUsers): void {
    const request = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));
    const params = new URLSearchParams(request.request.urlWithParams.split('?')[1]);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('20');
    request.flush({
      content: users,
      page: 0,
      size: 20,
      totalElements: users.length,
      totalPages: 1,
    });
  }

  it('loads paginated users on init and renders them in the table', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();
    http.verify();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Alice Atlas');
    expect(text).toContain('bob@example.com');
    expect(fixture.componentInstance.loading()).toBe(false);
  });

  it('sends the search query parameter to the backend', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();

    fixture.componentInstance.applySearch('ali');

    const searchReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));
    const params = new URLSearchParams(searchReq.request.urlWithParams.split('?')[1]);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('20');
    expect(params.get('q')).toBe('ali');

    searchReq.flush({
      content: [sampleUsers[0]],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.users()).toHaveLength(1);
  });

  it('disables another user via PATCH /status and prevents self-disable', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();

    fixture.componentInstance.toggleStatus(sampleUsers[0]);
    http.expectNone('/api/v1/admin/users/admin-1/status');

    fixture.componentInstance.toggleStatus(sampleUsers[1]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });

    const patchReq = http.expectOne('/api/v1/admin/users/user-2/status');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body).toEqual({ enabled: false });
    patchReq.flush({ ...sampleUsers[1], enabled: false });
    fixture.detectChanges();
    http.verify();

    const updatedBob = fixture.componentInstance.users().find((u) => u.id === 'user-2');
    expect(updatedBob?.enabled).toBe(false);
  });

  it('updates another user roles via PATCH /roles and prevents self-demotion', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();

    fixture.componentInstance.toggleAdminRole(sampleUsers[0]);
    http.expectNone('/api/v1/admin/users/admin-1/roles');

    fixture.componentInstance.toggleAdminRole(sampleUsers[1]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });

    const patchReq = http.expectOne('/api/v1/admin/users/user-2/roles');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body).toEqual({ roles: ['USER', 'ADMIN'] });
    patchReq.flush({ ...sampleUsers[1], roles: ['USER', 'ADMIN'] });
    fixture.detectChanges();
    http.verify();

    const updatedBob = fixture.componentInstance.users().find((u) => u.id === 'user-2');
    expect(updatedBob?.roles).toEqual(['USER', 'ADMIN']);
  });

  it('opens user details and profile panels, then closes them', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();
    http.verify();

    fixture.componentInstance.viewUser(sampleUsers[0]);
    fixture.detectChanges();
    expect(fixture.componentInstance.panelMode()).toBe('details');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('User Details');

    fixture.componentInstance.viewProfile(sampleUsers[0]);
    fixture.detectChanges();
    expect(fixture.componentInstance.panelMode()).toBe('profile');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('User Profile');

    fixture.componentInstance.closePanel();
    fixture.detectChanges();
    expect(fixture.componentInstance.selectedUser()).toBeNull();
  });

  it('deletes a user after confirmation and closes their open panel', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();

    fixture.componentInstance.viewUser(sampleUsers[1]);

    const dialog = TestBed.inject(Dialog);
    vi.spyOn(dialog, 'open').mockReturnValue({ closed: of(true) } as ReturnType<Dialog['open']>);

    fixture.componentInstance.deleteUser(sampleUsers[1]);

    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });

    const deleteReq = http.expectOne('/api/v1/admin/users/user-2');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush(null);

    const reloadReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));
    expect(new URLSearchParams(reloadReq.request.urlWithParams.split('?')[1]).get('page')).toBe('0');
    reloadReq.flush({
      content: [sampleUsers[0]],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.users().map((u) => u.id)).toEqual(['admin-1']);
    expect(fixture.componentInstance.selectedUser()).toBeNull();
  });

  it('steps back one page when deleting the last user on a later page', () => {
    const { fixture } = render();
    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users')).flush({
      content: sampleUsers,
      page: 0,
      size: 20,
      totalElements: 21,
      totalPages: 2,
    });

    fixture.componentInstance.goToPage(1);
    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users')).flush({
      content: [sampleUsers[1]],
      page: 1,
      size: 20,
      totalElements: 21,
      totalPages: 2,
    });
    fixture.detectChanges();

    const dialog = TestBed.inject(Dialog);
    vi.spyOn(dialog, 'open').mockReturnValue({ closed: of(true) } as ReturnType<Dialog['open']>);

    fixture.componentInstance.deleteUser(sampleUsers[1]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });
    http.expectOne('/api/v1/admin/users/user-2').flush(null);

    const reloadReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));
    expect(new URLSearchParams(reloadReq.request.urlWithParams.split('?')[1]).get('page')).toBe('0');
    reloadReq.flush({
      content: [sampleUsers[0]],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    http.verify();

    expect(fixture.componentInstance.page()).toBe(0);
  });

  it('switches to moderation tab, lists items, and hides content', () => {
    const { fixture } = render();
    flushInitialPage();
    fixture.detectChanges();

    fixture.componentInstance.switchTab('moderation');
    const modReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation'));
    const params = new URLSearchParams(modReq.request.urlWithParams.split('?')[1]);
    expect(params.get('type')).toBe('TRIP');
    modReq.flush({
      content: sampleModeration,
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Casablanca Weekend');

    fixture.componentInstance.toggleModerationHidden(sampleModeration[0]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });

    const hideReq = http.expectOne('/api/v1/admin/moderation/TRIP/trip-1');
    expect(hideReq.request.method).toBe('PATCH');
    expect(hideReq.request.body).toEqual({ hidden: true });
    hideReq.flush(null);

    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation')).flush({
      content: [{ ...sampleModeration[0], hiddenAt: '2026-12-14T05:00:00Z' }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    http.verify();
  });

  it('shows clear messages for 403 and 409 conflicts', () => {
    const { fixture } = render();
    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'))
      .flush({}, { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();

    expect(fixture.componentInstance.loading()).toBe(false);
    expect(fixture.componentInstance.error()).toContain('403');

    fixture.componentInstance.loadUsers(0);
    flushInitialPage();

    fixture.componentInstance.toggleAdminRole(sampleUsers[1]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });
    http
      .expectOne('/api/v1/admin/users/user-2/roles')
      .flush({ code: 'LAST_ADMIN_REQUIRED' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.error()).toContain('admin');
  });

  it('updates admin UI copy and active errors when the language changes', () => {
    const { fixture, locale } = render();
    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'))
      .flush({}, { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();
    http.verify();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Refresh');
    expect(el.textContent).toContain('Not allowed (403)');

    locale.set('fr');
    fixture.detectChanges();
    expect(el.textContent).toContain('Actualiser');
    expect(el.textContent).toContain('Action non autorisée (403)');

    locale.set('ar');
    fixture.detectChanges();
    expect(el.textContent).toContain('تحديث');
    expect(el.textContent).toContain('غير مسموح (403)');
  });

  it('clears search, refreshes current tab, and ignores out-of-range pagination', () => {
    const { fixture } = render();
    flushInitialPage();

    fixture.componentInstance.applySearch('bob');
    http.expectOne((r) => r.urlWithParams.includes('q=bob')).flush({
      content: [sampleUsers[1]],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    fixture.componentInstance.clearSearch();
    const clearReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));
    expect(clearReq.request.urlWithParams).not.toContain('q=');
    clearReq.flush({
      content: sampleUsers,
      page: 0,
      size: 20,
      totalElements: 2,
      totalPages: 1,
    });

    fixture.componentInstance.goToPage(-1);
    fixture.componentInstance.goToPage(1);
    http.expectNone((r) => r.urlWithParams.startsWith('/api/v1/admin/users'));

    fixture.componentInstance.refresh();
    flushInitialPage();
    http.verify();
  });

  it('does not delete a user when confirmation dialog is cancelled', () => {
    const { fixture } = render();
    flushInitialPage();

    const dialog = TestBed.inject(Dialog);
    vi.spyOn(dialog, 'open').mockReturnValue({ closed: of(false) } as ReturnType<Dialog['open']>);

    fixture.componentInstance.deleteUser(sampleUsers[1]);
    http.expectNone('/api/v1/admin/users/user-2');
    http.verify();
  });

  it('filters moderation by type and visibility and restores hidden content', () => {
    const { fixture } = render();
    flushInitialPage();

    fixture.componentInstance.switchTab('moderation');
    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation')).flush({
      content: sampleModeration,
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    fixture.componentInstance.setModerationType('CHAT_MESSAGE');
    const typeReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation'));
    expect(typeReq.request.urlWithParams).toContain('type=CHAT_MESSAGE');
    typeReq.flush({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    });

    fixture.componentInstance.setModerationFilter('hidden');
    const filterReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation'));
    expect(filterReq.request.urlWithParams).toContain('hidden=true');
    const hiddenItem: ModerationItem = {
      ...sampleModeration[0],
      type: 'CHAT_MESSAGE',
      hiddenAt: '2026-12-14T05:00:00Z',
    };
    filterReq.flush({
      content: [hiddenItem],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    fixture.componentInstance.toggleModerationHidden(hiddenItem);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });
    const restoreReq = http.expectOne('/api/v1/admin/moderation/CHAT_MESSAGE/trip-1');
    expect(restoreReq.request.body).toEqual({ hidden: false });
    restoreReq.flush(null);

    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/moderation')).flush({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    });
    http.verify();
  });

  it('shows clear messages for 401 unauthorized and 409 self-lockout errors', () => {
    const { fixture } = render();
    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'))
      .flush({}, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    expect(fixture.componentInstance.error()).toContain('401');

    fixture.componentInstance.loadUsers(0);
    flushInitialPage();

    fixture.componentInstance.toggleStatus(sampleUsers[1]);
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf-token' });
    http
      .expectOne('/api/v1/admin/users/user-2/status')
      .flush({ code: 'ADMIN_SELF_LOCKOUT' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.error()).toContain('your own admin account');
  });
});

describe('/admin route access', () => {
  function setupRouteTest(initialState: AuthState, roles: string[] = []) {
    const state$ = new BehaviorSubject<AuthState>(initialState);
    const authMock = {
      authState: signal(initialState),
      authState$: state$.asObservable(),
      ready$: state$.pipe(
        filter((s) => s !== 'initializing'),
        take(1),
      ),
      currentUser: signal(roles.length ? { id: 'user-1', roles } : null),
      hasRole: (role: string) => roles.includes(role),
      readLogoutReason: () => null,
    };

    TestBed.configureTestingModule({
      imports: [translocoTesting()],
      providers: [
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: authMock },
        {
          provide: LanguageService,
          useValue: {
            locale: signal('en'),
            languages: [{ code: 'en', region: 'US', label: 'English', dir: 'ltr' }],
          },
        },
      ],
    });
  }

  it('redirects unauthenticated users to /login', async () => {
    setupRouteTest('unauthenticated');
    await RouterTestingHarness.create('/admin');
    expect(TestBed.inject(Router).url).toBe('/login?returnUrl=%2Fadmin&reason=AUTH_REQUIRED');
  });

  it('redirects authenticated non-admins to /forbidden', async () => {
    setupRouteTest('authenticated', ['USER']);
    await RouterTestingHarness.create('/admin');
    expect(TestBed.inject(Router).url).toBe('/forbidden');
  });

  it('allows authenticated ADMIN users to open /admin', async () => {
    setupRouteTest('authenticated', ['ADMIN']);
    const harness = await RouterTestingHarness.create('/admin');

    const http = TestBed.inject(HttpTestingController);
    http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users')).flush({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    });
    harness.detectChanges();
    http.verify();

    expect(TestBed.inject(Router).url).toBe('/admin');
    expect(harness.routeNativeElement?.textContent).toContain('Hello admin');
  });
});
