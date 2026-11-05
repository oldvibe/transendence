import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthGate } from '@/features/auth/pages/auth-gate';
@Component({
	selector: 'app-auth-layout',
	imports: [RouterLink, RouterOutlet, TranslocoDirective, AuthGate],
	templateUrl: './auth-layout.html',
	styleUrl: './auth-layout.scss',
})

export class AuthLayout {
	
}

