import { Component, inject } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@/core/services/notification.service';
import { TranslocoPipe } from '@jsverse/transloco';

@Component({
  selector: 'app-toast-container',
  standalone: true,
  imports: [MatIconModule, TranslocoPipe],
  templateUrl: './toast.html',
  styleUrl: './toast.scss'
})
export class ToastContainer {
  private readonly notifications = inject(NotificationService);
  readonly toasts = this.notifications.toasts;

  dismiss(id: number): void {
    this.notifications.dismiss(id);
  }
}
