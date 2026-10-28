import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from './core/layout/navbar/navbar';
import { FooterComponent } from './core/layout/footer/footer';
import { LanguageService } from './core/services/language.service';
import { NotificationService } from './core/services/notification.service';
import { inject } from '@angular/core';
import { Dir } from '@angular/cdk/bidi';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NavbarComponent, FooterComponent, Dir],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})

export class App {
  protected readonly title = signal('frontend');
  protected readonly language = inject(LanguageService);
  protected readonly notificationService = inject(NotificationService);
  
  constructor() {
    this.notificationService.success('Welcome to Transcendence, Wach bghiti ndir lik Lmi7lala?');
  }
}
