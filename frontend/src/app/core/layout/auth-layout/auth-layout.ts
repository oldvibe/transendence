import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
	selector: 'app-auth-layout',
	imports: [RouterLink, RouterOutlet, TranslocoDirective],
	templateUrl: './auth-layout.html',
	styleUrl: './auth-layout.scss',
})

export class AuthLayout {
	
}
