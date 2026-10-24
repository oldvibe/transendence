import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

@Component({
    selector: 'app-register',
    imports: [FormsModule, RouterLink],
    templateUrl: './register.html',
    styleUrl: './register.scss',
})

export class Register {
    username: string = '';
    email: string = '';
    password: string = '';
    termsAccepted: boolean = false;
}
