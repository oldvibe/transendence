// google-identity.service.ts
import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { inject, Injectable, PLATFORM_ID } from '@angular/core';
import { environment } from '@/../environments/environment.development';
import { Subject } from 'rxjs';

interface GoogleCredentialResponse {
  credential: string;
}

interface GoogleAccountsId {
  initialize(options: {
    client_id: string;
    callback: (response: GoogleCredentialResponse) => void;
  }): void;

  renderButton(
    parent: HTMLElement,
    options: {
      theme: 'outline' | 'filled_blue' | 'filled_black';
      size: 'large';
      shape: 'rectangular';
      text: 'continue_with';
      width: number;
      logo_alignment: 'left' | 'center' | 'right';
      locale: string;
    },
  ): void;
}

interface GoogleIdentityServices {
  accounts?: { id?: GoogleAccountsId };
}

declare global {
  interface Window {
    google?: GoogleIdentityServices;
  }
}

const SCRIPT_SRC = 'https://accounts.google.com/gsi/client';

const POLL_INTERVAL_MS = 100;
const LOAD_TIMEOUT_MS = 10_000;

@Injectable({ providedIn: 'root' })
export class GoogleIdentityService {
  private readonly document = inject(DOCUMENT);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly credentialsSubject = new Subject<string>();

  private accountsId: GoogleAccountsId | null = null;
  private initialization: Promise<void> | null = null;

  readonly credentials$ = this.credentialsSubject.asObservable();

  initialize(): Promise<void> {
    if (!isPlatformBrowser(this.platformId)) {
      return Promise.resolve();
    }

    if (this.initialization) {
      return this.initialization;
    }

    const attempt = this.setUp();
    this.initialization = attempt;
    attempt.catch(() => {
      if (this.initialization === attempt) {
        this.initialization = null; // next caller retries instead of reusing the failure
      }
    });

    return attempt;
  }

  renderButton(parent: HTMLElement, locale: string, width = 400): void {
    if (!this.accountsId) {
      throw new Error('Google Identity Services has not been initialized.');
    }

    this.accountsId.renderButton(parent, {
      theme: 'outline',
      size: 'large',
      shape: 'rectangular',
      text: 'continue_with',
      width: 800,
      logo_alignment: 'center',
      locale,
    });
  }

  private async setUp(): Promise<void> {
    if (!environment.googleClientId) {
      throw new Error('Google Sign-In client ID is not configured.');
    }

    const id = await this.loadAccountsId();
    id.initialize({
      client_id: environment.googleClientId,
      callback: (response) => {
        if (response.credential) {
          this.credentialsSubject.next(response.credential);
        }
      },
    });
    this.accountsId = id;
  }

  private readAccountsId(): GoogleAccountsId | null {
    return this.document.defaultView?.google?.accounts?.id ?? null;
  }

  private ensureScript(): HTMLScriptElement {
    const existing = this.document.querySelector<HTMLScriptElement>(`script[src="${SCRIPT_SRC}"]`);
    if (existing) {
      return existing;
    }

    const script = this.document.createElement('script');
    script.src = SCRIPT_SRC;
    script.async = true;
    script.defer = true;
    this.document.head.appendChild(script);
    return script;
  }

  private loadAccountsId(): Promise<GoogleAccountsId> {
    const ready = this.readAccountsId();
    if (ready) {
      return Promise.resolve(ready);
    }

    const script = this.ensureScript();

    return new Promise<GoogleAccountsId>((resolve, reject) => {
      const startedAt = Date.now();

      const stop = (): void => {
        clearInterval(timer);
        script.removeEventListener('error', onError);
      };
      
      const fail = (message: string): void => {
        stop();
        script.remove(); // a failed tag is useless; the next attempt appends a fresh one
        reject(new Error(message));
      };
      const onError = (): void => fail('Google Identity Services failed to load.');

      const timer = setInterval(() => {
        const id = this.readAccountsId();
        if (id) {
          stop();
          resolve(id);
        } else if (Date.now() - startedAt >= LOAD_TIMEOUT_MS) {
          fail('Google Identity Services did not load in time.');
        }
      }, POLL_INTERVAL_MS);

      script.addEventListener('error', onError);
    });
  }
}