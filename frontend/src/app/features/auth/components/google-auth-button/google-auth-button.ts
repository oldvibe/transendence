import { isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, DestroyRef, ElementRef, ErrorHandler, OnDestroy, PLATFORM_ID, inject, output, viewChild } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { distinctUntilChanged } from 'rxjs';
import { GoogleIdentityService } from './google-identity.service';

@Component({
  selector: 'app-google-auth-button',
  templateUrl: './google-auth-button.html',
  styleUrl: './google-auth-button.scss',
  imports: [TranslocoDirective],
})
export class GoogleAuthButton implements AfterViewInit, OnDestroy {
  readonly credential = output<string>();

  private readonly locale = inject(LanguageService).locale;
  private readonly destroyRef = inject(DestroyRef);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly errorHandler = inject(ErrorHandler);
  private readonly googleIdentity = inject(GoogleIdentityService);
  private readonly buttonHost = viewChild.required<ElementRef<HTMLElement>>('googleButtonHost');
  private readonly localeChanges = toObservable(this.locale);
  private renderedLocale: string | null = null;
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

    void this.googleIdentity.initialize().then(
      () => {
        if (this.destroyed) {
          return;
        }
        this.googleInitialized = true;
        this.renderGoogleButton(this.locale());
      },
      (error: unknown) => this.errorHandler.handleError(error),
    );
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.buttonHost().nativeElement.replaceChildren();
  }

  private renderGoogleButton(locale: string): void {
    if (this.destroyed) {
      return;
    }

    const host = this.buttonHost().nativeElement;
    host.replaceChildren();

    try {
      this.googleIdentity.renderButton(host, locale);
      this.renderedLocale = locale;
    } catch (error) {
      this.errorHandler.handleError(error);
    }
  }
}
