import { Component, HostListener } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from './core/layout/navbar/navbar';
import { FooterComponent } from './core/layout/footer/footer';
import { LanguageService } from './core/services/language.service';
import { NotificationService } from './core/services/notification.service';
import { inject } from '@angular/core';
import { Dir } from '@angular/cdk/bidi';
import { ToastContainer } from './shared/components/toast/toast';
import { AuthService } from './core/auth/auth.service';
import { SplashComponent } from './core/layout/auth-layout/splash/splash';
import { AuthBannerComponent } from './core/layout/auth-layout/banner/banner';
import { NavigationBarComponent } from './core/layout/navigation-bar/navigation-bar';
import { TranslocoService } from '@jsverse/transloco';

@HostListener('document:keydown.escape')

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NavbarComponent, FooterComponent, Dir, ToastContainer, SplashComponent, AuthBannerComponent, NavigationBarComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})


export class App {
  protected readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  protected readonly notificationService = inject(NotificationService);
  protected authService = inject(AuthService);

  onEscape(): void {

    if (this.notificationService.toasts().length > 0) {
      this.notificationService.dismiss(this.notificationService.toasts()[0].id);
    }
  }

}
