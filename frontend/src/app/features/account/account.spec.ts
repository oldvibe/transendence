import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { Dialog } from '@angular/cdk/dialog';
import { NEVER, of } from 'rxjs';
import { TranslocoService } from '@jsverse/transloco';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { NotificationService } from '@/core/services/notification.service';
import { NavigationService } from '@/core/services/navigation.service';
import { LanguageService } from '@/core/services/language.service';
import { ThemeService } from '@/core/services/theme.service';
import { Account } from './account';

describe('account settings', () => {
  let page: Account;
  let patchUser: ReturnType<typeof vi.fn>;
  let setCurrentUser: (user: { image?: string; displayName: string; email: string } | null) => void;
  let uploadCurrentUserAvatar: ReturnType<typeof vi.fn>;
  let removeCurrentUserAvatar: ReturnType<typeof vi.fn>;
  let loadCurrentUser: ReturnType<typeof vi.fn>;
  let openDialog: ReturnType<typeof vi.fn>;
  let setLocale: ReturnType<typeof vi.fn>;
  let setDirection: ReturnType<typeof vi.fn>;
  let setThemePreference: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: vi.fn(() => 'blob:preview') });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: vi.fn() });
    patchUser = vi.fn(() => of({}));
    uploadCurrentUserAvatar = vi.fn(() => of(undefined));
    removeCurrentUserAvatar = vi.fn(() => of(undefined));
    loadCurrentUser = vi.fn(() => of({}));
    openDialog = vi.fn(() => ({ closed: of(true) }));
    setLocale = vi.fn();
    setDirection = vi.fn();
    setThemePreference = vi.fn();
    const currentUser = signal<{ image?: string; displayName: string; email: string } | null>({
      image: '/api/v1/media/uploads/example',
      displayName: 'Alice',
      email: 'alice@example.test',
    });
    setCurrentUser = currentUser.set;

    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: {
            currentUser,
            loadCurrentUser,
            patchUser,
            uploadCurrentUserAvatar,
            removeCurrentUserAvatar,
          },
        },
        { provide: NotificationService, useValue: { success: vi.fn() } },
        { provide: NavigationService, useValue: {} },
        {
          provide: LanguageService,
          useValue: {
            languages: [
              { code: 'en', label: 'English' },
              { code: 'fr', label: 'Français' },
              { code: 'ar', label: 'العربية' },
            ],
            locale: signal('en'),
            directionPreference: signal('auto'),
            setLocale,
            setDirection,
          },
        },
        { provide: ThemeService, useValue: { preference: signal('dark'), setPreference: setThemePreference } },
        { provide: Dialog, useValue: { open: openDialog } },
        { provide: TranslocoService, useValue: { translate: (key: string) => key, langChanges$: NEVER } },
      ],
    });
    page = TestBed.runInInjectionContext(() => new Account());
  });

  afterEach(() => page.ngOnDestroy());

  it('delegates theme, language, and direction changes to their services', () => {
    page.changeTheme({ target: { value: 'light' } } as unknown as Event);
    page.changeLanguage({ target: { value: 'fr' } } as unknown as Event);
    page.changeDirection({ target: { value: 'rtl' } } as unknown as Event);

    expect(setThemePreference).toHaveBeenCalledWith('light');
    expect(setLocale).toHaveBeenCalledWith('fr');
    expect(setDirection).toHaveBeenCalledWith('rtl');
  });

  it('uploads the selected image through AuthService and releases its preview', () => {
    const file = new File(['data'], 'photo.png', { type: 'image/png' });
    page.selectAvatar({ target: { files: [file] } } as unknown as Event);
    expect(page.avatarPreview()).toBe('blob:preview');

    page.uploadAvatar();

    expect(uploadCurrentUserAvatar).toHaveBeenCalledWith(file);
    expect(loadCurrentUser).toHaveBeenCalledOnce();
    expect(page.avatarPreview()).toBeNull();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview');
  });

  it('rejects unsupported file types before calling AuthService', () => {
    const file = new File(['data'], 'file.txt', { type: 'text/plain' });
    page.selectAvatar({ target: { files: [file], value: 'file.txt' } } as unknown as Event);
    page.uploadAvatar();

    expect(page.avatarError()).toBe('account.avatar.invalidFile');
    expect(uploadCurrentUserAvatar).not.toHaveBeenCalled();
  });

  it('uses the translated confirmation dialog before removing the avatar', () => {
    page.removeAvatar();

    expect(openDialog).toHaveBeenCalledWith(expect.anything(), {
      data: {
        prompt: 'account.avatar.confirmRemove',
        confirm: 'account.avatar.remove',
        cancel: 'account.avatar.cancel',
      },
    });
    expect(removeCurrentUserAvatar).toHaveBeenCalledOnce();
  });

  it('fills displayName when the current user loads after account initialization', () => {
    setCurrentUser(null);
    TestBed.tick();
    page.ngOnInit();

    setCurrentUser({ displayName: 'Alice', email: 'alice@example.test' });
    TestBed.tick();

    expect(page.form.controls.displayName.value).toBe('Alice');
  });

  it('does not replace a displayName edit when the current user loads', () => {
    setCurrentUser(null);
    TestBed.tick();
    page.form.controls.displayName.setValue('Draft name');

    setCurrentUser({ displayName: 'Alice', email: 'alice@example.test' });
    TestBed.tick();

    expect(page.form.controls.displayName.value).toBe('Draft name');
  });

  it('updates account details without overwriting an uploaded image', () => {
    page.ngOnInit();
    page.form.controls.displayName.setValue('Alice Updated');
    page.updateAccount();

    expect(patchUser).toHaveBeenCalledWith({ displayName: 'Alice Updated' });
  });
});
