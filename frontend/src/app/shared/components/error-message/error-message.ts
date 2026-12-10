import { Component, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';

@Component({
    selector: 'app-error-message',
    imports: [TranslocoPipe],
    templateUrl: './error-message.html',
    styleUrl: './error-message.scss',
    standalone: true
})
export class ErrorMessage {

    readonly errorMessageTitle = input<string>('');
    readonly errorMessageDescription = input<string>('');
    readonly inline = input<boolean>(false);
    readonly retry = input<boolean>(false);
    readonly retryFn = input<() => void>(() => {});

    onRetry() {
        this.retryFn()();
    }
}