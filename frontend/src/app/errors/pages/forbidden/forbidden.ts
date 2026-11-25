import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-forbidden',
    imports: [TranslocoDirective],
    templateUrl: './forbidden.html',
    styleUrl: './forbidden.scss'
})
export class Forbidden {
}