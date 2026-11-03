import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import  { AuthService } from '@/core/auth/auth.service';
/*
Gurads use this component to display a splash screen while the authentication state is being determined.
It's an app level component, it determines the state of the whole app 

*/

@Component({
  selector: 'app-splash',
  templateUrl: './splash.html',
  styleUrls: ['./splash.scss'],
})
export class SplashComponent {

    readonly auth = inject(AuthService);
    readonly authState = this.auth.authState;

}