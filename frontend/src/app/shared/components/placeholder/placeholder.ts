import { Component, input } from '@angular/core';

@Component({
  selector: 'app-placeholder',
  template: `
    <div
      [class]="className() + ' placeholder'"
      role="status"
      aria-busy="true"
      aria-label="Loading"
    ></div>
  `,
  styleUrl: './placeholder.scss',
})
export class Placeholder {

  readonly className = input<string>('');
}