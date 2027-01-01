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

  readonly variant = input<BadgeVariant>('neutral');
  readonly size = input<BadgeSize>('sm');
  readonly icon = input<string | null>(null);
  readonly dot = input(false);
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
