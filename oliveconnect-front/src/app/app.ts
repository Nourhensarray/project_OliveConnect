import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NotificationResponse } from './core/models/notification.model';
import { DevAuthService } from './core/services/dev-auth.service';
import { NotificationService } from './core/services/notification.service';

@Component({
  imports: [CommonModule, FormsModule, RouterOutlet, RouterLink, RouterLinkActive],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  readonly devAuth = inject(DevAuthService);
  private readonly notificationService = inject(NotificationService);

  email = 'agri@olive.tn';
  password = '';
  readonly title = signal('OliveConnect');
  readonly notifications = signal<NotificationResponse[]>([]);
  readonly showNotifications = signal(false);
  readonly unreadCount = computed(
    () => this.notifications().filter((n) => !n.lue).length
  );

  constructor() {
    effect(() => {
      this.devAuth.sessionVersion();
      if (this.devAuth.currentEmail()) {
        this.chargerNotifications();
      } else {
        this.notifications.set([]);
      }
    });
  }

  chargerNotifications(): void {
    this.notificationService.mesNotifications().subscribe({
      next: (list) => this.notifications.set(list),
      error: () => this.notifications.set([]),
    });
  }

  toggleNotifications(): void {
    this.showNotifications.update((v) => !v);
    if (this.showNotifications()) {
      this.chargerNotifications();
    }
  }

  marquerLue(id: string): void {
    this.notificationService.marquerCommeLue(id).subscribe({
      next: (updated) => {
        this.notifications.update((list) =>
          list.map((n) => (n.id === updated.id ? updated : n))
        );
      },
      error: () => {},
    });
  }

  connecter(): void {
    if (!this.email.trim() || !this.password) {
      return;
    }
    this.devAuth.login(this.email, this.password);
  }

  deconnecter(): void {
    this.devAuth.logout();
  }
}
