import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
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
import { ThemeService } from '@/core/services/theme.service';
import { ProfileDropdownComponent } from './components/profile-dropdown/profile-dropdown';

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
    ProfileDropdownComponent,
  ],
  
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss'
})

export class NavbarComponent {
  readonly language = inject<LanguageService>(LanguageService);
  readonly theme = inject(ThemeService);
  private readonly breakpointObserver = inject(BreakpointObserver);
  private readonly navigation = inject(NavigationService);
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
  isDropdownOpen = signal(false);
  readonly isDesktop = toSignal(
    this.breakpointObserver.observe('(min-width: 1286px)').pipe(
      tap(({ matches }) => {
        if (matches) this.isCollapsed = true;
      }),
      map(({ matches }) => matches),
    ),
    { initialValue: this.breakpointObserver.isMatched('(min-width: 1286px)') },
  );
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

  logout() {
    this.auth.logout();
    this.closeMenu();
    void this.navigation.goto(APP_ROUTES.login);
  }  
}
