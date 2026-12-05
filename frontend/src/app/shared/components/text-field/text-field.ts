import { Component, signal, inject, input, output, computed } from '@angular/core';
import { ControlValueAccessor, NgControl } from '@angular/forms';
import { getFormErrorMessage } from '@/shared/validators/form.validators';

let nextId = 0;

@Component({
    selector: 'app-text-field',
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
    readonly className = input<string>();
    readonly id = input<string>();
    readonly ariaInvalid = input<boolean | null>(null);
    readonly ariaDescribedBy = input<string | null>(null);
    readonly errorMessages = input<Record<string, string>>({});
    readonly blur = output<void>();
    readonly inputId = computed(() => this.id() ?? this.uid);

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

    isInvalid(): boolean {
      return !!this.ngControl.invalid && !!this.ngControl.touched;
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

