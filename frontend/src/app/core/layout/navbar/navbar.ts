import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { DOCUMENT } from '@angular/common';
import { Component, inject, computed, signal, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { TranslocoDirective } from '@jsverse/transloco';
import { RouterLink, RouterLinkActive, UrlTree } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { DropdownComponent } from '@/shared/components/dropdown/dropdown';
import { NavLink } from '@/shared/models/nav.types';

@Component({
  selector: 'app-navbar',
  imports: [
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    RouterLink,
    RouterLinkActive,
    TranslocoDirective,
    DropdownComponent,
  ],
  
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss'
})

export class NavbarComponent {
  readonly language = inject<LanguageService>(LanguageService);
  private readonly navigation = inject(NavigationService);
  private readonly document = inject(DOCUMENT);
  private readonly auth = inject(AuthService);
  readonly authState = this.auth.authState;

  readonly signInUrl = this.navigation.to(APP_ROUTES.login);
  readonly signUpUrl = this.navigation.to(APP_ROUTES.register);
  readonly homeUrl = this.navigation.to(APP_ROUTES.home);
  readonly accountUrl = this.navigation.to(APP_ROUTES.account);

  readonly desktopDropdown = viewChild<DropdownComponent>('desktopDropdown');
  readonly mobileDropdown = viewChild<DropdownComponent>('mobileDropdown');

  isCollapsed = true;
  isDarkTheme = localStorage.getItem('atlasmatch-theme') !== 'light';
  isDropdownOpen = signal(false);

  readonly to = computed(() => {
    return this.authState() === 'authenticated'
      ? (this.auth.isAdmin() ? APP_ROUTES.admin : APP_ROUTES.account) : APP_ROUTES.register;
  });

  readonly links: NavLink[] = [
      { type: 'link', key: 'nav.links.matches', url: this.navigation.to(APP_ROUTES.matches), icon: 'sports_soccer' },
      { type: 'link', key: 'nav.links.cities', url: this.navigation.to(APP_ROUTES.cities), icon: 'location_on' },
      { type: 'link', key: 'nav.links.trip', url: this.navigation.to(APP_ROUTES.trips), icon: 'train' },
              { type: 'link', key: 'nav.links.community', url: this.navigation.to(APP_ROUTES.community), icon: 'group' },
      
      {
          type: 'dropdown', key: 'nav.links.discover', url: null, icon: 'explore', items: [
      
          
  { type: 'link', key: 'all', url: '/matches' },
  { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
  { type: 'link', key: 'past', url: '/matches/past' },
  
  { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
  { type: 'link', key: 'past', url: '/matches/past' },

  { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
  { type: 'link', key: 'past', url: '/matches/past' },
          ]
      }

  ];

  readonly toggleMenu = () => this.isCollapsed = !this.isCollapsed;
  readonly closeMenu = () => this.isCollapsed = true;

  toggleTheme() {
    this.isDarkTheme = !this.isDarkTheme;
    localStorage.setItem('atlasmatch-theme', this.isDarkTheme ? 'dark' : 'light');
    this.applyTheme();
  }

  private applyTheme() {
    if (this.isDarkTheme) {
      this.document.documentElement.removeAttribute('data-theme');
    } else {
      this.document.documentElement.setAttribute('data-theme', 'light');
    }
}
  
  constructor() {
      this.applyTheme();
  }
}
