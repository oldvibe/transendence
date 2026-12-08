import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink, TranslocoDirective],
  templateUrl: './not-found.html',
  styleUrl: './not-found.scss',
})

export class NotFound {

  readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);
}
