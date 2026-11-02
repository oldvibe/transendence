import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import  { AuthService } from '@/core/auth/auth.service';
import { toSignal } from '@angular/core/rxjs-interop';
/*
Gurads use this component to display a splash screen while the authentication state is being determined.
It's an app level component, it determines the state of the whole app 

*/

@Component({
  selector: 'app-splash',
  templateUrl: './splash.html',
  styleUrls: ['./splash.scss'],
})
export class SplashComponent implements OnInit, OnDestroy {

    readonly authState = toSignal(inject(AuthService).authState$,
        { requireSync: true });

    readonly auth = inject(AuthService);
    private dismissTimer?: ReturnType<typeof setTimeout>;

    ngOnInit(): void {
        this.dismissTimer = setTimeout(() => {
            if (this.authState() === 'initializing') {
                this.auth.debugSetState('unauthenticated');
            }
        }, 5000);
    }

    ngOnDestroy(): void {
        if (this.dismissTimer) {
            clearTimeout(this.dismissTimer);
        }
    }

}