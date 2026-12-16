import { Component, signal, inject, input, output, computed } from '@angular/core';
import { ControlValueAccessor, NgControl } from '@angular/forms';
import { getFormErrorMessage } from '@/shared/validators/form.validators';
import { TranslocoPipe } from '@jsverse/transloco';

let nextId = 0;

@Component({
    selector: 'app-text-field',
    imports: [TranslocoPipe],
    templateUrl: './text-field.html',
    styleUrl: './text-field.scss',
})
export class TextFieldComponent implements ControlValueAccessor {

  readonly value = signal<string | boolean>('');
  readonly disabled = signal(false);

  private readonly ngControl = inject(NgControl, { self: true });
  private readonly uid = `text-field-${nextId++}`;

  readonly label = input.required<string>();
  readonly type = input<string>('text');
  readonly placeholder = input<string>('');
  readonly autocomplete = input<string>('off');
  readonly inputMode = input<string | null>(null);
  readonly maxLength = input<number | null>(null);
  readonly pattern = input<string | null>(null);
  readonly className = input<string>();
  readonly id = input<string>();
  readonly ariaInvalid = input<boolean | null>(null);
  readonly ariaDescribedBy = input<string | null>(null);
  readonly errorMessages = input<Record<string, string>>({});
  readonly hint = input<string>('');
  readonly rows = input<number>(0);
  readonly leadingIcon = input<string | null>(null);
  readonly trailingIcon = input<string | null>(null);
  readonly passwordToggle = input<boolean>(false);
  readonly revealed = signal(false);

  readonly resolvedType = computed(() =>
    this.passwordToggle() && this.type() === 'password' && this.revealed() ? 'text' : this.type()
  );

  readonly blur = output<void>();
  readonly inputId = computed(() => this.id() ?? this.uid);

  readonly isTextarea = computed(() => this.type() === 'textarea' || this.rows() > 0);
  readonly errorId = computed(() => `${this.inputId()}-error`);
  readonly hintId = computed(() => `${this.inputId()}-hint`);

  readonly controlClass = computed(() =>
    [
      'am-field__input',
      this.isTextarea() ? 'am-field__textarea' : '',
      this.className(),
    ].filter(Boolean).join(' ')
  );

  readonly checkboxClass = computed(() =>
    ['am-check__input', this.className()].filter(Boolean).join(' ')
  );

  describedBy(): string | null {
    const ids = [
      this.ariaDescribedBy(),
      this.hint() ? this.hintId() : null,
      this.isInvalid() ? this.errorId() : null,
    ].filter(Boolean);
    return ids.length ? ids.join(' ') : null;
  }

    private onChange: (value: string | boolean) => void = () => {};
    private onTouched: () => void = () => {};

    constructor() {
      this.ngControl.valueAccessor = this;
    }

    writeValue(value: string | boolean | null): void { this.value.set(value ?? ''); }
    registerOnChange(fn: (value: string | boolean) => void): void { this.onChange = fn; }
    registerOnTouched(fn: () => void): void { this.onTouched = fn; }
    setDisabledState(isDisabled: boolean): void { this.disabled.set(isDisabled); }

    onInput(value: string): void {
      this.value.set(value);
      this.onChange(value);
    }

    onCheckboxChange(value: boolean): void {
      this.value.set(value);
      this.onChange(value);
    }

    onBlur(): void {
      this.onTouched();
      this.blur.emit();
    }

    togglePassword(): void {
      this.revealed.update((revealed) => !revealed);
    }

    isInvalid(): boolean {
      const control = this.ngControl.control;
      const interacted = !!this.ngControl.touched || !!control?.dirty;
      return !!this.ngControl.invalid && interacted;
    }

    hasInvalidValue(): boolean {
      return !!this.ngControl.control?.dirty && !!this.ngControl.invalid;
    }

    hasValidValue(): boolean {
      return !!this.ngControl.control?.dirty && !!this.ngControl.valid;
    }

    errorMessage(): string | null {
      if (this.ngControl.control) {
        return getFormErrorMessage(this.ngControl.control, this.errorMessages());
      }
      return null;
    }
}
