
import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-grid-placeholder',
  templateUrl: './grid-placeholder.html',
  imports: [TranslocoDirective],
})
export class GridPlaceholder {
  readonly length = input<number>(6);
  readonly placeholders = computed(() => Array.from({ length: this.length() }));
}
