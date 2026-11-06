
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

@Component({
    selector: 'app-footer',
    imports: [RouterLink, TranslocoDirective],
    templateUrl: './footer.html',
    styleUrl: './footer.scss'
})

export class FooterComponent {
    readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);

    links = [
        { key: 'footer.links.github', url: 'https://github.com/oldvibe/transendence' },
        { key: 'footer.links.privacyPolicy', url: '/privacy-policy' },
        { key: 'footer.links.termsOfService', url: '/terms-of-service' }
    ]
    copyrightYear = new Date().getFullYear();
    copyrightHolder = 'Transendence';
}
