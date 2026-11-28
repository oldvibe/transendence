import { Component } from '@angular/core';

@Component({
    selector: 'app-forbidden',
    templateUrl: './forbidden.html',
    styleUrl: './forbidden.scss'
})
export class Forbidden {

    readonly message = 'You do not have permission to access this page.';
}