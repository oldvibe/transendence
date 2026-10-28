

import { Injectable, signal, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

export type ToastType = 'success' | 'error' | 'info' | 'warning';

export interface Toast {
    id: number;
    type: ToastType;
    message: string;
    duration?: number; // Duration in milliseconds
}

@Injectable({ providedIn: 'root' })
export class NotificationService {

    private readonly snackBar: MatSnackBar = inject(MatSnackBar);
    readonly toasts = signal<Toast[]>([]);
    private nextId = 0;

    show(type: ToastType, message: string, duration = 5000) {
        const id = this.nextId++;
        this.toasts.update(toasts => [...toasts,  { id, type, message, duration }]);
    
        if (duration > 0) {
            setTimeout(() => this.dismiss(id), duration);
        }
    }

    success(message: string) {
        this.snackBar.open(message, 'Close', { duration: 3000, panelClass: ['success-snackbar'] });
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

    dismiss(id: number) {
        this.toasts.update(toasts => toasts.filter(toast => toast.id !== id));
    }
}
