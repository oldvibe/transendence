import { ErrorResponse } from '@/core/auth/auth.models';
import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const notBlank: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (typeof value === 'string' && value.trim() === '') {
        return { notBlank: true };
    }

    return null;
};

/** Check the length of the text that remains after surrounding spaces are removed. */
export const trimmedMinLength = (minimum: number): ValidatorFn => (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;
    if (typeof value !== 'string' || value.trim().length === 0) return null;
    const actualLength = value.trim().length;
    return actualLength < minimum ? { minlength: { requiredLength: minimum, actualLength } } : null;
};

export const oneWord: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (!notWhitespace(control)) {
        return null;
    }
    
    if (typeof value === 'string' && value.trim().split(/\s+/).length > 1) {
        return { oneWord: true };
    }

    return null;
}

export const notWhitespace: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (typeof value === 'string' && value.trim() === '') {
        return { notWhitespace: true };
    }

    return null;
}

export function getFormErrorMessage(
    control: AbstractControl,
    messages: Readonly<Record<string, string>>
): string | null {

    const errorName = Object.keys(messages).find((name) => control.hasError(name));
    return errorName ? messages[errorName] : null;
}

export function readBackendError(error: any): ErrorResponse | null {
    if (error && error.error && typeof error.error === 'object') {
        const backendError = error.error;
        return {
            timestamp: backendError.timestamp,
            status: backendError.status,
            code: backendError.code,
            message: backendError.message,
            path: backendError.path,
            fieldErrors: backendError.fieldErrors || null,
        };
    }
    return null;
}

export const validUrl: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (typeof value === 'string' && value.trim() !== '') {
        try {
            new URL(value);
            return null;
        } catch {
            return { validUrl: true };
        }
    }

    return null;
}

export const isHttps: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;

    if (typeof value === 'string' && value.trim() !== '') {
        try {
            const url = new URL(value);
            if (url.protocol !== 'https:') {
                return { isHttps: true };
            }
            return null;
        } catch {
            return { isHttps: true };
        }
    }

    return null;
}
