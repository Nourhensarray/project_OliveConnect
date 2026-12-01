import { HttpHeaders } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';

@Injectable({
  providedIn: 'root',
})
export class DevAuthService {
  private readonly tokenKey = 'olive_basic_auth';
  private readonly emailKey = 'olive_dev_email';

  readonly currentEmail = signal<string | null>(localStorage.getItem(this.emailKey));
  readonly sessionVersion = signal(0);

  login(email: string, password: string): void {
    const cleanEmail = email.trim();
    const token = btoa(`${cleanEmail}:${password}`);
    localStorage.setItem(this.tokenKey, token);
    localStorage.setItem(this.emailKey, cleanEmail);
    this.currentEmail.set(cleanEmail);
    this.sessionVersion.update((v) => v + 1);
  }

  logout(): void {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.emailKey);
    this.currentEmail.set(null);
    this.sessionVersion.update((v) => v + 1);
  }

  getAuthHeaders(): HttpHeaders {
    const token = localStorage.getItem(this.tokenKey);
    if (token) {
      return new HttpHeaders({ Authorization: `Basic ${token}` });
    }
    return new HttpHeaders();
  }
}
