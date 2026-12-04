import { Component, inject } from '@angular/core';

import { AuthService } from '@/core/auth/auth.service';

@Component({
    selector: 'app-admin',
    templateUrl: './admin.html',
    styleUrl: './admin.scss'
})

export class Admin {
    private readonly authService = inject(AuthService);
    

}
