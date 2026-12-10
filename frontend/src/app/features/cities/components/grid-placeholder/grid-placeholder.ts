// This component displays the city-card grid while the data is loading.
// The layout mirrors the loaded grid: three columns on desktop, two on tablet, one on mobile.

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
