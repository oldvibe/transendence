import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { Account } from './account';

describe('profile image upload', () => {
  let page: Account;
  let http: HttpTestingController;
  let patchUser: ReturnType<typeof vi.fn>;
  beforeEach(() => {
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: vi.fn(() => 'blob:preview') });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: vi.fn() });
    patchUser = vi.fn(() => of({}));
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { currentUser: signal({ image: '/api/v1/media/uploads/example', displayName: 'Alice', email: 'alice@example.test' }), loadCurrentUser: () => of({}), patchUser } },
      { provide: NotificationService, useValue: { success: vi.fn() } },
      { provide: NavigationService, useValue: {} }] });
    page = TestBed.runInInjectionContext(() => new Account());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => { page.ngOnDestroy(); http.verify(); });
  it('sends a selected image as multipart and releases its preview', () => {
    const file = new File(['data'], 'photo.png', { type: 'image/png' });
    page.selectAvatar({ target: { files: [file] } } as unknown as Event);
    expect(page.avatarPreview()).toBe('blob:preview');
    page.uploadAvatar();
    const request = http.expectOne('/api/v1/users/me/avatar');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.get('file')).toBe(file);
    request.flush({ image: '/api/v1/media/uploads/example' });
    expect(page.avatarPreview()).toBeNull();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview');
  });
  it('rejects unsupported file types before sending a request', () => {
    const file = new File(['data'], 'file.txt', { type: 'text/plain' });
    page.selectAvatar({ target: { files: [file], value: 'file.txt' } } as unknown as Event);
    page.uploadAvatar();
    expect(page.avatarError()).toContain('JPEG or PNG');
    http.expectNone('/api/v1/users/me/avatar');
  });
  it('updates account details without overwriting an uploaded image', () => {
    page.ngOnInit();
    page.form.controls.displayName.setValue('Alice Updated');
    page.updateAccount();
    expect(patchUser).toHaveBeenCalledWith({ displayName: 'Alice Updated', email: 'alice@example.test' });
  });
});
