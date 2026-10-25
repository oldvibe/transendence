import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';


@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink, TranslocoDirective],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})

export class Login {

    username: string = '';
    password: string = '';

}

