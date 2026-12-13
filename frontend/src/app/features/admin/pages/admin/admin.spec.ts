/**
 * ============================================================================
 * Mini Documentation — admin.spec.ts
 * ============================================================================
 * Purpose:
 *   Unit tests for the `Admin` user management page.
 *
 * What Is Tested:
 *   1. Fetching paginated `/api/v1/admin/users?page=0&size=20` on init.
 *   2. Submitting a search query sends `?search=ali` and resets to page 0.
 *   3. Toggling account status calls `PATCH /api/v1/admin/users/:id/status`
 *      with `{ enabled: false }`.
 *   4. Self-protection prevents disabling or deleting the signed-in admin.
 *   5. Opening `'details'` and `'profile'` inspector panels, and closing them.
 *   6. Confirming deletion calls `DELETE /api/v1/admin/users/:id`.
 *   7. Displaying a clear error message when the server returns HTTP 403.
 * ============================================================================
 */

import { Dialog } from '@angular/cdk/dialog';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { AdminUser } from '../../models/admin.model';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { Admin } from './admin';

describe('admin page', () => {
  let http: HttpTestingController;

  /** Sample users returned by mock HTTP responses. */
  const sampleUsers: AdminUser[] = [
    {
      id: 'admin-1',
      email: 'alice@example.com',
      displayName: 'Alice Atlas',
      image: null,
      anonymous: false,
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
      twoFactorEnabled: false,
      enabled: true,
      roles: ['USER'],
    },
  ];

  /**
   * Helper to mount `Admin` with fake HTTP, English locale, and signed-in `admin-1`.
   */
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

  /** Flushes the initial `GET /api/v1/admin/users?page=0&size=20` request. */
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
    expect(params.get('search')).toBe('ali');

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

    // Trying to disable the signed-in admin (`admin-1`) should do nothing.
    fixture.componentInstance.toggleStatus(sampleUsers[0]);
    http.expectNone('/api/v1/admin/users/admin-1/status');

    // Disabling `user-2` sends PATCH with `{ enabled: false }`.
    fixture.componentInstance.toggleStatus(sampleUsers[1]);
    const patchReq = http.expectOne('/api/v1/admin/users/user-2/status');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body).toEqual({ enabled: false });
    patchReq.flush({ ...sampleUsers[1], enabled: false });
    fixture.detectChanges();
    http.verify();

    const updatedBob = fixture.componentInstance.users().find((u) => u.id === 'user-2');
    expect(updatedBob?.enabled).toBe(false);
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

    const deleteReq = http.expectOne('/api/v1/admin/users/user-2');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush(null);
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.users().map((u) => u.id)).toEqual(['admin-1']);
    expect(fixture.componentInstance.selectedUser()).toBeNull();
  });

  it('shows a clear 403 message when access is forbidden', () => {
    const { fixture } = render();

    http
      .expectOne((r) => r.urlWithParams.startsWith('/api/v1/admin/users'))
      .flush({}, { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();
    http.verify();

    expect(fixture.componentInstance.loading()).toBe(false);
    expect(fixture.componentInstance.error()).toContain('403');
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
});
