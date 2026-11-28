import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-placeholder',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
    <div
      [class]="className() + ' placeholder'"
      role="status"
      aria-busy="true"
      [attr.aria-label]="t('errors.loading')"
    ></div>
    </ng-container>
  `,
  styleUrl: './placeholder.scss',
})
export class Placeholder {
  readonly className = input<string>('');
}
