import { Component, inject } from '@angular/core';

import { AuthService } from '@/core/auth/auth.service';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-admin',
    imports: [TranslocoDirective],
    templateUrl: './admin.html',
    styleUrl: './admin.scss'
})

export class Admin {
    private readonly authService = inject(AuthService);
    

}
