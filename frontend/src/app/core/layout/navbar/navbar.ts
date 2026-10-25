import { LanguageService } from '@/core/services/language.service';
import { DOCUMENT } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-navbar',
    imports: [MatButtonModule, MatIconModule, MatMenuModule, RouterLink, RouterLinkActive, TranslocoDirective],
    templateUrl: './navbar.html',
    styleUrl: './navbar.scss'
})

export class NavbarComponent {
    readonly language = inject<LanguageService>(LanguageService);
    private readonly document = inject(DOCUMENT);

    isCollapsed = true;
    isDarkTheme = localStorage.getItem('transendence-theme') !== 'light';

    constructor() {
        this.applyTheme();
    }
    
    links = [
        { key: 'nav.links.matches', url: '/matches', icon: 'sports_soccer' },
        { key: 'nav.links.cities', url: '/cities', icon: 'location_on' },
        { key: 'nav.links.trip', url: '/trip', icon: 'train' },
        { key: 'nav.links.community', url: '/community', icon: 'group' },
    ];

    toggleMenu() {
        this.isCollapsed = !this.isCollapsed;
    }

    closeMenu() {
        this.isCollapsed = true;
    }

    toggleTheme() {
        this.isDarkTheme = !this.isDarkTheme;
        localStorage.setItem('transendence-theme', this.isDarkTheme ? 'dark' : 'light');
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