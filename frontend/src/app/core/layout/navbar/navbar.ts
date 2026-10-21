import { DOCUMENT } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink, RouterLinkActive } from '@angular/router';


@Component({
    selector: 'app-navbar',
    imports: [MatButtonModule, MatIconModule, RouterLink, RouterLinkActive],
    templateUrl: './navbar.html',
    styleUrl: './navbar.scss'
})

export class NavbarComponent {
    private readonly document = inject(DOCUMENT);

    isCollapsed = true;
    isDarkTheme = localStorage.getItem('transendence-theme') !== 'light';

    constructor() {
        this.applyTheme();
    }
    
    links = [
        { name: 'Matches', url: '/matches', icon: 'sports_soccer' },
        { name: 'Cities', url: '/cities', icon: 'location_on' },
        { name: 'Trip', url: '/trip', icon: 'train' },
        { name: 'Community', url: '/community', icon: 'group' },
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