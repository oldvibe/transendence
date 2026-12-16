import { Component, computed, input } from '@angular/core';

export type ProgressBarVariant = 'primary' | 'secondary' | 'success' | 'danger';
export type ProgressBarSize = 'small' | 'medium' | 'large';

@Component({
  selector: 'app-progress-bar',
  standalone: true,
  templateUrl: './progress-bar.html',
  styleUrl: './progress-bar.scss',
})
export class ProgressBar {
  readonly value = input<number>(0);
  readonly max = input<number>(100);
  readonly variant = input<ProgressBarVariant>('primary');
  readonly size = input<ProgressBarSize>('medium');
  readonly showLabel = input(false);
  readonly indeterminate = input(false);
  readonly animated = input(true);
  readonly label = input<string | null>(null);

  readonly safeMax = computed(() => {
    const max = this.max();
    return Number.isFinite(max) && max > 0 ? max : 100;
  });

  readonly clampedValue = computed(() => {
    const value = this.value();
    if (!Number.isFinite(value)) {
      return 0;
    }
    return Math.min(Math.max(value, 0), this.safeMax());
  });

  readonly percent = computed(() => {
    if (this.indeterminate()) {
      return 0;
    }
    return (this.clampedValue() / this.safeMax()) * 100;
  });

  readonly percentLabel = computed(() => `${Math.round(this.percent())}%`);

  readonly valueText = computed(() =>
    this.indeterminate() ? null : `${this.percentLabel()} (${this.clampedValue()} of ${this.safeMax()})`,
  );

  readonly barClass = computed(() =>
    [
      'am-progress-bar',
      `am-progress-bar--${this.size()}`,
      `am-progress-bar--${this.variant()}`,
      this.animated() ? 'am-progress-bar--animated' : '',
    ]
      .filter(Boolean)
      .join(' '),
  );
}
