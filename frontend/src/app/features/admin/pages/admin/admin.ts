import { Component, OnInit, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { API_CONFIG } from '@/core/api/api.config';
import { ApiClient } from '@/core/api/client/api-client.service';
import { User } from '@/core/auth/auth.models';

type UsersResponse = User[] | { content?: User[] };

@Component({
  selector: 'app-admin',
  imports: [TranslocoDirective],
  templateUrl: './admin.html',
  styleUrl: './admin.scss',
})
export class Admin implements OnInit {
  private readonly api = inject(ApiClient);
  private readonly usersEndpoint = `${API_CONFIG.BASE_URL}${API_CONFIG.ADMIN}/users`;

  readonly users = signal<User[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly deletingId = signal<string | null>(null);
  readonly selectedUser = signal<User | null>(null);
  readonly panelMode = signal<'user' | 'profile' | null>(null);

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.get<UsersResponse>(this.usersEndpoint).subscribe({
      next: (res) => {
        const list = Array.isArray(res) ? res : (res.content ?? []);
        this.users.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load users.');
        this.loading.set(false);
      },
    });
  }

  viewUser(user: User): void {
    this.selectedUser.set(user);
    this.panelMode.set('user');
  }

  viewProfile(user: User): void {
    this.selectedUser.set(user);
    this.panelMode.set('profile');
  }

  closePanel(): void {
    this.selectedUser.set(null);
    this.panelMode.set(null);
  }

  deleteUser(user: User): void {
    if (!window.confirm(`Delete user "${user.displayName || user.email}" from database?`)) {
      return;
    }

    this.deletingId.set(user.id);
    this.error.set(null);

    this.api.delete<void>(`${this.usersEndpoint}/${encodeURIComponent(user.id)}`).subscribe({
      next: () => {
        this.users.update((list) => list.filter((item) => item.id !== user.id));
        if (this.selectedUser()?.id === user.id) {
          this.closePanel();
        }
        this.deletingId.set(null);
      },
      error: () => {
        this.error.set('Failed to delete user.');
        this.deletingId.set(null);
      },
    });
  }
}
