import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

interface FooterLink {
    key: string;
    url: string;
}

@Component({
    selector: 'app-footer',
    imports: [RouterLink, TranslocoDirective],
    templateUrl: './footer.html',
    styleUrl: './footer.scss'
})

export class FooterComponent {
    readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);

    readonly exploreLinks: FooterLink[] = [
        { key: 'nav.links.cities', url: APP_ROUTES.cities },
        { key: 'nav.links.matches', url: APP_ROUTES.matches },
        { key: 'nav.links.hotels', url: APP_ROUTES.hotels },
        { key: 'nav.links.restaurants', url: APP_ROUTES.restaurants },
        { key: 'nav.links.places', url: APP_ROUTES.places },
        { key: 'nav.links.transport', url: APP_ROUTES.transport },
    ];

    readonly accountLinks: FooterLink[] = [
        { key: 'nav.account.trips', url: APP_ROUTES.trips },
        { key: 'nav.signIn', url: APP_ROUTES.login },
        { key: 'nav.signUp', url: APP_ROUTES.register },
    ];

    readonly legalLinks: FooterLink[] = [
        { key: 'footer.links.termsOfService', url: APP_ROUTES.legalTerms },
        { key: 'footer.links.privacyPolicy', url: APP_ROUTES.legalPrivacy },
    ];

    readonly githubUrl = 'https://github.com/oldvibe/transendence';

    copyrightYear = new Date().getFullYear();
    copyrightHolder = 'Transendence';
}
