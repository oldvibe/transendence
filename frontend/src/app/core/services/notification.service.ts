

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
    // readonly toasts = signal<Toast[]>([]);
    // private nextId = 0;

    show(type: ToastType, message: string, duration = 5000) {
        this.snackBar.open(message, 'Close', { duration, panelClass: ['toast-snackbar', type + '-snackbar'] });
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
