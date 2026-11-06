import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from './core/layout/navbar/navbar';
import { FooterComponent } from './core/layout/footer/footer';
import { LanguageService } from './core/services/language.service';
import { NotificationService } from './core/services/notification.service';
import { inject } from '@angular/core';
import { Dir } from '@angular/cdk/bidi';
import { ToastContainerComponent } from './shared/components/toast/toast';
import { AuthService } from './core/auth/auth.service';
import { SplashComponent } from './core/layout/auth-layout/splash/splash';
import { AuthBannerComponent } from './core/layout/auth-layout/banner/banner';
import { NavigationBarComponent } from './core/layout/navigation-bar/navigation-bar';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NavbarComponent, FooterComponent, Dir, ToastContainerComponent, SplashComponent, AuthBannerComponent, NavigationBarComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})

export class App {
  protected readonly language = inject(LanguageService);
  protected readonly notificationService = inject(NotificationService);
  protected authService = inject(AuthService);
}
