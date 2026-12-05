import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, ElementRef, OnDestroy, PLATFORM_ID, inject, input, output, signal, viewChild } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { environment } from '@/../environments/environment.development';

export type GoogleAuthMode = 'login' | 'register';

interface GoogleCredentialResponse {
  credential: string;
}

interface GoogleIdentityServices {
  accounts: {
    id: {
      initialize(options: {
        client_id: string;
        callback: (response: GoogleCredentialResponse) => void;
      }): void;
      renderButton(
        parent: HTMLElement,
        options: {
          type: 'standard';
          theme: 'outline';
          size: 'large';
          text: 'signin_with' | 'signup_with';
          shape: 'rectangular';
          width: number;
        },
      ): void;
    };
  };
}

let googleScriptLoad: Promise<void> | null = null;

function loadGoogleIdentityServices(document: Document): Promise<void> {
  const browserWindow = document.defaultView as (Window & { google?: GoogleIdentityServices }) | null;
  if (browserWindow?.google) {
    return Promise.resolve();
  }
  if (googleScriptLoad) {
    return googleScriptLoad;
  }

  const scriptLoad = new Promise<void>((resolve, reject) => {
    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.onload = () => {
      if (browserWindow?.google) {
        resolve();
      } else {
        script.remove();
        reject(new Error('Google Identity Services did not initialize.'));
      }
    };
    script.onerror = () => {
      script.remove();
      reject(new Error('Google Identity Services failed to load.'));
    };
    document.head.appendChild(script);
  });
  const retryableLoad = scriptLoad.catch((error: unknown) => {
    googleScriptLoad = null;
    throw error;
  });
  googleScriptLoad = retryableLoad;
  return retryableLoad;
}

@Component({
  selector: 'app-google-auth-button',
  imports: [TranslocoDirective],
  templateUrl: './google-auth-button.html',
})
export class GoogleAuthButton implements AfterViewInit, OnDestroy {
  readonly mode = input.required<GoogleAuthMode>();
  readonly disabled = input(false);
  readonly credential = output<string>();

  private readonly document = inject(DOCUMENT);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly buttonHost = viewChild.required<ElementRef<HTMLElement>>('googleButtonHost');
  private destroyed = false;
  readonly loading = signal(false);
  readonly errorKey = signal<string | null>(null);

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }

    if (!environment.googleClientId) {
      this.errorKey.set('auth.google.notConfigured');
      return;
    }

    this.loading.set(true);
    loadGoogleIdentityServices(this.document).then(
      () => {
        if (this.destroyed) {
          return;
        }

        const browserWindow = this.document.defaultView as (Window & { google?: GoogleIdentityServices }) | null;
        const google = browserWindow?.google;
        if (!google) {
          this.errorKey.set('auth.google.loadError');
          this.loading.set(false);
          return;
        }

        google.accounts.id.initialize({
          client_id: environment.googleClientId,
          callback: (response) => {
            if (response.credential && !this.destroyed) {
              this.credential.emit(response.credential);
            }
          },
        });
        google.accounts.id.renderButton(this.buttonHost().nativeElement, {
          type: 'standard',
          theme: 'outline',
          size: 'large',
          text: this.mode() === 'register' ? 'signup_with' : 'signin_with',
          shape: 'rectangular',
          width: 320,
        });
        this.loading.set(false);
      },
      () => {
        if (!this.destroyed) {
          this.errorKey.set('auth.google.loadError');
          this.loading.set(false);
        }
      },
    );
  }

  ngOnDestroy(): void {
    this.destroyed = true;
  }
}
