import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { DOCUMENT } from '@angular/common';
import { Component, inject, computed, signal, viewChild } from '@angular/core';
import { BreakpointObserver } from '@angular/cdk/layout';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { TranslocoDirective } from '@jsverse/transloco';
import { RouterLink, RouterLinkActive, UrlTree } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map, tap } from 'rxjs';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { Dropdown } from '@/shared/components/dropdown/dropdown';
import { NavLink } from '@/shared/models/nav.types';
import { Avatar } from '@/shared/components/avatar/avatar';
import { Backdrop } from '@/shared/components/backdrop/backdrop';

@Component({
  selector: 'app-navbar',
  imports: [
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    RouterLink,
    RouterLinkActive,
    TranslocoDirective,
    Dropdown,
    Avatar,
  ],
  
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss'
})

export class NavbarComponent {
  readonly language = inject<LanguageService>(LanguageService);
  private readonly breakpointObserver = inject(BreakpointObserver);
  private readonly navigation = inject(NavigationService);
  private readonly document = inject(DOCUMENT);
  readonly auth = inject(AuthService);
  readonly authState = this.auth.authState;

  readonly signInUrl = this.navigation.to(APP_ROUTES.login);
  readonly signUpUrl = this.navigation.to(APP_ROUTES.register);
  readonly homeUrl = this.navigation.to(APP_ROUTES.home);
  readonly accountUrl = this.navigation.to(APP_ROUTES.account);
  readonly tripsUrl = this.navigation.to(APP_ROUTES.trips);


  readonly desktopDropdown = viewChild<Dropdown>('desktopDropdown');
  readonly mobileDropdown = viewChild<Dropdown>('mobileDropdown');

  readonly desktopProfileDropdown = viewChild<Dropdown>('desktopProfileDropdown');
  readonly mobileProfileDropdown = viewChild<Dropdown>('mobileProfileDropdown');

  isCollapsed = true;
  readonly isDesktop = toSignal(
    this.breakpointObserver.observe('(min-width: 1286px)').pipe(
      tap(({ matches }) => {
        if (matches) this.isCollapsed = true;
      }),
      map(({ matches }) => matches),
    ),
    { initialValue: this.breakpointObserver.isMatched('(min-width: 1286px)') },
  );
  isDarkTheme = localStorage.getItem('atlasmatch-theme') !== 'light';
  isDropdownOpen = signal(false);

  readonly to = computed(() => {
    return this.authState() === 'authenticated'
      ? (this.auth.isAdmin() ? APP_ROUTES.admin : APP_ROUTES.account) : APP_ROUTES.register;
  });

  readonly links: NavLink[] = [
    { type: 'link', key: 'nav.links.matches', url: this.navigation.to(APP_ROUTES.matches), icon: 'sports_soccer' },
    { type: 'link', key: 'nav.links.cities', url: this.navigation.to(APP_ROUTES.cities), icon: 'location_on' },
    { type: 'link', key: 'nav.links.community', url: this.navigation.to(APP_ROUTES.community), icon: 'group' },
    { type: 'dropdown', key: 'nav.links.discover', url: null, icon: 'explore',
        items: [
          { type: 'link', key: 'nav.links.places', url: this.navigation.to(APP_ROUTES.places), icon: 'place' },
          { type: 'link', key: 'nav.links.hotels', url: this.navigation.to(APP_ROUTES.hotels), icon: 'hotel' },
          { type: 'link', key: 'nav.links.restaurants', url: this.navigation.to(APP_ROUTES.restaurants), icon: 'restaurant' },
          { type: 'link', key: 'nav.links.transport', url: this.navigation.to(APP_ROUTES.transport), icon: 'directions' },
        ]
    },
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
// debug only !!!!!!!!!!!!!!!!!!!!!!!1
  logout() {
    console.log('Logging out...');

  }
  
  constructor() {
    this.applyTheme();
  }

}
