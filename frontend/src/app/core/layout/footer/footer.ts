
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-footer',
    imports: [RouterLink, TranslocoDirective],
    templateUrl: './footer.html',
    styleUrl: './footer.scss'
})

export class FooterComponent {
    links = [
        { key: 'footer.links.github', url: 'https://github.com/oldvibe/transendence' },
        { key: 'footer.links.privacyPolicy', url: '/privacy-policy' },
        { key: 'footer.links.termsOfService', url: '/terms-of-service' }
    ]
    copyrightYear = new Date().getFullYear();
    copyrightHolder = 'Transendence';
}
