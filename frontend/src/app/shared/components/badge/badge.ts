import { Component, computed, input, output } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';

export type BadgeVariant = 'neutral' | 'success' | 'warning' | 'danger' | 'brand';
export type BadgeSize = 'sm' | 'md';

@Component({
  selector: 'app-badge',
  imports: [NgTemplateOutlet],
  templateUrl: './badge.html',
  styleUrl: './badge.scss',
})
export class Badge {

  /** Visual tone. */
  readonly variant = input<BadgeVariant>('neutral');
  readonly size = input<BadgeSize>('sm');
  /** Material Symbols name rendered before the label. */
  readonly icon = input<string | null>(null);
  /** Leading status dot instead of an icon. */
  readonly dot = input(false);
  /** Renders a toggleable filter chip (`<button aria-pressed>`) instead of a static pill. */
  readonly interactive = input(false);
  readonly pressed = input(false);

  readonly pressedChange = output<boolean>();

  readonly badgeClass = computed(() =>
    [
      'am-badge',
      `am-badge--${this.variant()}`,
      `am-badge--${this.size()}`,
      this.interactive() ? 'am-badge--interactive' : '',
    ].filter(Boolean).join(' ')
  );

  toggle(): void {
    this.pressedChange.emit(!this.pressed());
  }
}
