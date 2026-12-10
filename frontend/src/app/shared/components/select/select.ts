import { Component, computed, inject, input, output, signal } from '@angular/core';
import { ControlValueAccessor, NgControl } from '@angular/forms';
import { getFormErrorMessage } from '@/shared/validators/form.validators';

export interface SelectOption {
  value: string | number;
  label: string;
  disabled?: boolean;
}

let nextId = 0;

@Component({
  selector: 'app-select',
  templateUrl: './select.html',
  styleUrl: './select.scss',
})
export class SelectComponent implements ControlValueAccessor {

  readonly value = signal<string>('');
  readonly disabled = signal(false);

  private readonly ngControl = inject(NgControl, { self: true });
  private readonly uid = `select-${nextId++}`;

  readonly label = input.required<string>();
  readonly options = input<SelectOption[]>([]);
  readonly placeholder = input<string>('');
  readonly hint = input<string>('');
  readonly id = input<string>();
  readonly className = input<string>();
  readonly errorMessages = input<Record<string, string>>({});
  readonly blur = output<void>();

  readonly inputId = computed(() => this.id() ?? this.uid);
  readonly errorId = computed(() => `${this.inputId()}-error`);
  readonly hintId = computed(() => `${this.inputId()}-hint`);

  readonly controlClass = computed(() =>
    ['am-field__input', 'am-field__select', this.className()].filter(Boolean).join(' ')
  );

  describedBy(): string | null {
    const ids = [
      this.hint() ? this.hintId() : null,
      this.isInvalid() ? this.errorId() : null,
    ].filter(Boolean);
    return ids.length ? ids.join(' ') : null;
  }

  private onChange: (value: string | number) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    this.ngControl.valueAccessor = this;
  }

  writeValue(value: string | number | null): void {
    this.value.set(value === null || value === undefined ? '' : String(value));
  }

  registerOnChange(fn: (value: string | number) => void): void { this.onChange = fn; }
  registerOnTouched(fn: () => void): void { this.onTouched = fn; }
  setDisabledState(isDisabled: boolean): void { this.disabled.set(isDisabled); }

  isSelected(value: string | number): boolean {
    return String(value) === this.value();
  }

  onSelect(rawValue: string): void {
    const match = this.options().find((option) => String(option.value) === rawValue);
    this.value.set(rawValue);
    this.onChange(match ? match.value : rawValue);
  }

  onBlur(): void {
    this.onTouched();
    this.blur.emit();
  }

  isInvalid(): boolean {
    return !!this.ngControl.invalid && !!this.ngControl.touched;
  }

  errorMessage(): string | null {
    if (this.ngControl.control) {
      return getFormErrorMessage(this.ngControl.control, this.errorMessages());
    }
    return null;
  }
}
