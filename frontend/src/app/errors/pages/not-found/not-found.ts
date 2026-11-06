import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  templateUrl: './not-found.html',
  styleUrl: './not-found.scss',
})

export class NotFound {

  readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);

  message = 'Oops! The page you are looking for does not exist. It might have been moved or deleted.';
}
