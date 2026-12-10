import { Component, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';

@Component({
    selector: 'app-empty-message',
    imports: [TranslocoPipe],
    templateUrl: './empty-message.html',
    styleUrl: './empty-message.scss',
    standalone: true
})
export class EmptyMessage {

    readonly title = input<string>('');
    readonly description = input<string>('');
    /** Material Symbols name shown above the copy. */
    readonly icon = input<string>('inbox');
}
