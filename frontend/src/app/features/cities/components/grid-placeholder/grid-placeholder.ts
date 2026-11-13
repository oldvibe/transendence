
// This component displays the city-card grid while the data is loading.
// The layout is three columns on desktop, two on tablet, and one on mobile.

import { Component, signal } from '@angular/core';
import { Placeholder } from '@/shared/components/placeholder/placeholder';

@Component({
  selector: 'app-grid-placeholder',
  templateUrl: './grid-placeholder.html',
  styleUrl: './grid-placeholder.scss',
  imports: [Placeholder],
})

export class GridPlaceholder {  
  readonly placeholders = Array.from({ length: 6 });
}
