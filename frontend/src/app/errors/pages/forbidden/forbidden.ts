import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-forbidden',
    imports: [RouterLink, TranslocoDirective],
    templateUrl: './forbidden.html',
    styleUrl: './forbidden.scss'
})
export class Forbidden {

  readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);
}