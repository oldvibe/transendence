

import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'info' | 'warning';

export interface Toast {
    id: number;
    type: ToastType;
    message: string;
    duration: number; // Duration in milliseconds
}

@Injectable({ providedIn: 'root' })
export class NotificationService {

    private readonly toasts_ = signal<Toast[]>([]);
    private nextId = 0;
    readonly toasts = this.toasts_.asReadonly();

    private show(type: ToastType, message: string, duration = 5000) {
        const newToast: Toast = {
            id: this.nextId++,
            type,
            message,
            duration
        };
        this.toasts_.update(toasts => [...toasts, newToast]);
        setTimeout(() => this.dismiss(newToast.id), duration);
    }

    dismiss(id: number) {
        this.toasts_.update(toasts => toasts.filter(toast => toast.id !== id));
    }

    success(message: string) {
        this.show('success', message);
    }

    error(message: string) {
        this.show('error', message);
    }

    warning(message: string) {
        this.show('warning', message);
    }

    info(message: string) {
        this.show('info', message);
    }
}
