import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, DestroyRef, ElementRef, ErrorHandler, OnDestroy, PLATFORM_ID, inject, output, viewChild } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { environment } from '@/../environments/environment.development';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { distinctUntilChanged } from 'rxjs';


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
          theme: 'outline';
          size: 'large';
          shape: 'rectangular';
          text: 'continue_with';
          width: number;
          logo_alignment: 'left' | 'center' | 'right';
          locale: string;
        },
      ): void;
    };
  };
}

declare global {
  interface Window {
    google?: GoogleIdentityServices;
  }
}

@Component({
  selector: 'app-google-auth-button',
  templateUrl: './google-auth-button.html',
  imports: [TranslocoDirective],
})
export class GoogleAuthButton implements AfterViewInit, OnDestroy {
  readonly credential = output<string>();

  private readonly locale = inject(LanguageService).locale;
  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly errorHandler = inject(ErrorHandler);
  private readonly buttonHost = viewChild.required<ElementRef<HTMLElement>>('googleButtonHost');
  private readonly localeChanges = toObservable(this.locale);
  private script: HTMLScriptElement | null = null;
  private google: GoogleIdentityServices | null = null;
  private renderedLocale: string | null = null;
  private destroyed = false;

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }

    this.localeChanges.pipe(
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe((locale) => {
      if (this.google && this.renderedLocale !== locale) {
        this.renderGoogleButton(this.google, locale);
      }
    });

    const google = this.document.defaultView?.google;
    if (google) {
      this.initializeGoogle(google);
      return;
    }

    this.script = this.document.querySelector<HTMLScriptElement>(
      'script[src="https://accounts.google.com/gsi/client"]',
    );
    if (!this.script) {
      this.errorHandler.handleError(new Error('Google Identity Services script was not found.'));
      return;
    }

    this.script.addEventListener('load', this.onScriptLoad);
    this.script.addEventListener('error', this.onScriptError);
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.removeScriptListeners();
    this.buttonHost().nativeElement.replaceChildren();
  }

  private readonly onScriptLoad = (): void => {
    this.removeScriptListeners();
    const google = this.document.defaultView?.google;
    if (!google) {
      this.errorHandler.handleError(new Error('Google Identity Services did not initialize.'));
      return;
    }

    this.initializeGoogle(google);
  };

  private readonly onScriptError = (): void => {
    this.removeScriptListeners();
    this.errorHandler.handleError(new Error('Google Identity Services failed to load.'));
  };

  private initializeGoogle(google: GoogleIdentityServices): void {
    if (this.destroyed) {
      return;
    }

    if (!environment.googleClientId) {
      this.errorHandler.handleError(new Error('Google Sign-In client ID is not configured.'));
      return;
    }

    try {
      google.accounts.id.initialize({
        client_id: environment.googleClientId,
        callback: (response) => {
          if (!this.destroyed && response.credential) {
            this.credential.emit(response.credential);
          }
        },
      });
      this.google = google;
      this.renderGoogleButton(google, this.locale());
    } catch (error) {
      this.errorHandler.handleError(error);
    }
  }

  private renderGoogleButton(google: GoogleIdentityServices, locale: string): void {
    if (this.destroyed) {
      return;
    }

    const host = this.buttonHost().nativeElement;
    host.replaceChildren();

    try {
      google.accounts.id.renderButton(host, {
        theme: 'outline',
        size: 'large',
        shape: 'rectangular',
        text: 'continue_with',
        width: host.clientWidth,
        logo_alignment: 'center',
        locale,
      });
      this.renderedLocale = locale;
    } catch (error) {
      this.errorHandler.handleError(error);
    }
  }

  private removeScriptListeners(): void {
    this.script?.removeEventListener('load', this.onScriptLoad);
    this.script?.removeEventListener('error', this.onScriptError);
    this.script = null;
  }
}
