import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthGate } from '@/features/auth/pages/auth-gate';
import { NavigationService } from '@/core/services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { STADIUM_PHOTO } from '@/features/cities/city-photo-gallery';

@Component({
	selector: 'app-auth-layout',
	imports: [RouterLink, RouterOutlet, TranslocoDirective, AuthGate],
	templateUrl: './auth-layout.html',
	styleUrl: './auth-layout.scss',
})

export class AuthLayout {
	readonly homeUrl = inject(NavigationService).to(APP_ROUTES.home);
	readonly stadiumPhoto = STADIUM_PHOTO;
}
