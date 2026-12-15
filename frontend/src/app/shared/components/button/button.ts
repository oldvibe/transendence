import { Component, input, output, OnInit, OnChanges, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-button',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './button.html',
  styleUrl: './button.scss',
})
export class ButtonComponent implements OnInit, OnChanges {
  variant = input<'primary' | 'secondary' | 'outline' | 'ghost' | 'danger'>('primary');
  size = input<'small' | 'medium' | 'large'>('medium');
  disabled = input<boolean>(false);
  loading = input<boolean>(false);
  type = input<'button' | 'submit' | 'reset'>('button');
  block = input<boolean>(false);
  icon = input<string | null>(null);
  iconPosition = input<'start' | 'end'>('start');
  class = input<string | null>(null);
  click = output<MouseEvent>();

  ngOnInit(): void {}

  ngOnChanges(changes: SimpleChanges): void {}

  handleClick(event: MouseEvent): void {
    if (!this.disabled() && !this.loading()) {
      this.click.emit(event);
    }
  }
}
