import { AuthService } from '@/core/auth/auth.service';
import { LanguageService } from '@/core/services/language.service';
import { DOCUMENT } from '@angular/common';
import { Component, inject, computed } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

@Component({
    selector: 'app-navbar',
    imports: [MatButtonModule, MatIconModule, MatMenuModule, RouterLink, RouterLinkActive, TranslocoDirective],
    templateUrl: './navbar.html',
    styleUrl: './navbar.scss'
})

export class NavbarComponent {
    readonly language = inject<LanguageService>(LanguageService);
    private readonly document = inject(DOCUMENT);
    private readonly auth = inject(AuthService);
    readonly authState = this.auth.authState;
    private readonly navigation = inject(NavigationService);
    readonly homeUrl = this.navigation.to(APP_ROUTES.home);

    readonly to = computed(() => {
        return this.authState() === 'authenticated'
            ? (this.auth.isAdmin() ? APP_ROUTES.admin : APP_ROUTES.account) : APP_ROUTES.register;
    });

    isCollapsed = true;
    isDarkTheme = localStorage.getItem('atlasmatch-theme') !== 'light';

    constructor() {
        this.applyTheme();
    }
    
    links = [
        { key: 'nav.links.matches', url: this.navigation.to(APP_ROUTES.matches), icon: 'sports_soccer' },
        { key: 'nav.links.cities', url: this.navigation.to(APP_ROUTES.cities), icon: 'location_on' },
        { key: 'nav.links.trip', url: this.navigation.to(APP_ROUTES.trips), icon: 'train' },
        { key: 'nav.links.community', url: this.navigation.to(APP_ROUTES.community), icon: 'group' },
    ];

    toggleMenu() {
        this.isCollapsed = !this.isCollapsed;
    }

    closeMenu() {

        this.isCollapsed = true;
    }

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
}
