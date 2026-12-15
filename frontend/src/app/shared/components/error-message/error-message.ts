import { NgClass } from '@angular/common';
import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
    selector: 'app-error-message',
    imports: [NgClass, TranslocoDirective],
    templateUrl: './error-message.html',
    styleUrl: './error-message.scss',
    standalone: true
})
export class ErrorMessage {
  /** Title and description are shown as given: pass translated text, not a key. */
  readonly errorMessageTitle = input<string>('');
  readonly errorMessageDescription = input<string>('');
  readonly inline = input<boolean>(false);
  readonly retry = input<boolean>(false);
  readonly retryFn = input<() => void>(() => {});

  onRetry() {
    this.retryFn()();
  }
}