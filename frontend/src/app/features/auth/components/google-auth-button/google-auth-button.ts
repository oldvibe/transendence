import { isPlatformBrowser } from '@angular/common';
import { AfterViewInit, signal, Component, DestroyRef, ElementRef, ErrorHandler, OnDestroy, PLATFORM_ID, inject, output, viewChild } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { distinctUntilChanged } from 'rxjs';
import { GoogleIdentityService } from './google-identity.service';

/**
 * Google sign-in. Google's script is only loaded after the visitor asks for it,
 * so the other pages never contact Google.
 */
@Component({
  selector: 'app-google-auth-button',
  templateUrl: './google-auth-button.html',
  styleUrl: './google-auth-button.scss',
  imports: [TranslocoDirective],
})
export class GoogleAuthButton implements AfterViewInit, OnDestroy {
  readonly credential = output<string>();
  readonly activated = signal(false);

  private readonly locale = inject(LanguageService).locale;
  private readonly destroyRef = inject(DestroyRef);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly errorHandler = inject(ErrorHandler);
  readonly error = signal<string | null>(null);
  private readonly googleIdentity = inject(GoogleIdentityService);
  private readonly buttonHost = viewChild.required<ElementRef<HTMLElement>>('googleButtonHost');
  private readonly localeChanges = toObservable(this.locale);
  private renderedLocale: string | null = null;
  private renderedWidth = 0;
  private resizeObserver: ResizeObserver | null = null;
  private googleInitialized = false;
  private destroyed = false;

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }

    this.localeChanges.pipe(
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe((locale) => {
      if (this.googleInitialized && this.renderedLocale !== locale) {
        this.renderGoogleButton(locale);
      }
    });

    this.googleIdentity.credentials$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((credential) => this.credential.emit(credential));

    this.observeHostWidth();
  }

  /** Loads Google's script and replaces our button with Google's own. */
  activate(): void {
    this.error.set(null);
    this.activated.set(true);

    void this.googleIdentity.initialize().then(
      () => {
        if (this.destroyed) {
          return;
        }
        this.googleInitialized = true;
        this.renderGoogleButton(this.locale());
      },
      (error: unknown) => {
        this.activated.set(false);
        this.error.set('auth.google.loadError');
        this.errorHandler.handleError(error);
      },
    );
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.resizeObserver?.disconnect();
    this.resizeObserver = null;
    this.buttonHost().nativeElement.replaceChildren();
  }

  private observeHostWidth(): void {
    if (typeof ResizeObserver === 'undefined') {
      return;
    }

    this.resizeObserver = new ResizeObserver(() => {
      if (!this.googleInitialized || this.destroyed) {
        return;
      }

      const width = this.buttonHost().nativeElement.clientWidth;
      if (Math.abs(width - this.renderedWidth) >= 8) {
        this.renderGoogleButton(this.locale());
      }
    });
    this.resizeObserver.observe(this.buttonHost().nativeElement);
  }

  private renderGoogleButton(locale: string): void {
    if (this.destroyed) {
      return;
    }

    const host = this.buttonHost().nativeElement;
    if (host.clientWidth === 0) {
      return; // not laid out yet: the resize observer renders it
    }
    host.replaceChildren();

    try {
      const width = Math.min(host.clientWidth, 400);
      this.googleIdentity.renderButton(host, locale, width);
      this.renderedLocale = locale;
      this.renderedWidth = width;
    } catch (error) {
      this.error.set('auth.google.loadError');
    }
  }
}
