import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const notBlank: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (typeof value === 'string' && value.trim() === '') {
        return { notBlank: true };
    }

    return null;
};

export function getFormErrorMessage(
    control: AbstractControl,
    messages: Record<string, string>
): string | null {
    if (!control.touched) {
        return null;
    }

    const errorName = Object.keys(messages).find((name) => control.hasError(name));
    return errorName ? messages[errorName] : null;
}
