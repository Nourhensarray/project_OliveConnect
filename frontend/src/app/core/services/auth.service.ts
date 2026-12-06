
import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, Observable, of, tap } from 'rxjs';
import { environment } from '../../../environments/environment';

import {
  AuthResponse,
  LoginRequest,
  RoleName,
  User,
} from '../models/auth.models';

const TOKEN_KEY = 'oliveconnect_token';
const USER_KEY = 'oliveconnect_user';
const DROITS_KEY = 'oliveconnect_droits';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly apiUrl = environment.apiUrl.replace(/\/+$/, '').replace(/\/api$/, '');

  private readonly _token = signal<string | null>(this.readStorage(TOKEN_KEY));
  private readonly _user = signal<User | null>(this.readJson<User>(USER_KEY));
  private readonly _droits = signal<string[]>(
    this.readJson<string[]>(DROITS_KEY) ?? []
  );

  readonly currentUser = this._user.asReadonly();
  readonly droits = this._droits.asReadonly();
  readonly isAuthenticated = computed(() => !!this._token() && !!this._user());
  readonly userRole = computed<RoleName | null>(() => this._user()?.role ?? null);
  readonly isAdmin = computed(() => this._user()?.role === 'ADMINISTRATEUR');

  readonly fullName = computed(() => {
    const u = this._user();
    return u ? `${u.prenom} ${u.nom}` : '';
  });

  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.apiUrl}/api/auth/login`, credentials)
      .pipe(
        tap((response) => {
          if (response.token) {
            this.saveSession(response.token, response.user, response.droits);
          }
        })
      );
  }

  refreshMe(): Observable<AuthResponse | null> {
    if (!this._token()) {
      return of(null);
    }

    return this.http.get<AuthResponse>(`${this.apiUrl}/api/auth/me`).pipe(
      tap((response) => {
        const currentToken = this._token();

        if (currentToken) {
          this.saveSession(currentToken, response.user, response.droits);
        }
      }),
      catchError(() => {
        this.clearSession();
        return of(null);
      })
    );
  }

  changePassword(
    currentPassword: string,
    newPassword: string
  ): Observable<void> {
    return this.http.post<void>(
      `${this.apiUrl}/api/auth/change-password`,
      {
        currentPassword,
        newPassword,
      }
    );
  }

  updateProfile(
    payload: Pick<User, 'nom' | 'prenom' | 'email' | 'telephone'>
  ): Observable<User> {
    return this.http
      .post<User>(`${this.apiUrl}/api/auth/profile`, payload)
      .pipe(
        tap((user) => {
          const token = this._token();

          if (token) {
            this.saveSession(token, user, this._droits());
          }
        })
      );
  }

  logout(redirect = true): void {
    this.clearSession();

    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  getToken(): string | null {
    return this._token();
  }

  hasRole(roles: RoleName[]): boolean {
    const role = this.userRole();
    return !!role && roles.includes(role);
  }

  hasDroit(droit: string): boolean {
    return this._droits().includes(droit);
  }

  hasAnyDroit(requiredDroits: string[]): boolean {
    const granted = this._droits();
    return requiredDroits.some((d) => granted.includes(d));
  }

  getDefaultRoute(): string {
    const role = this.userRole();

    if (
      role === 'ADMINISTRATEUR' ||
      role === 'RESPONSABLE_COLLECTE' ||
      role === 'RESPONSABLE_PRESSOIR'
    ) {
      return '/dashboard';
    }

    if (role === 'AGRICULTEUR') {
      return '/vergers';
    }

    if (role === 'CHEF_EQUIPE') {
      return '/chef/tournees';
    }

    if (role === 'RESPONSABLE_LOGISTIQUE') {
      return '/logistique/ressources';
    }

    return '/profile';
  }

  private saveSession(token: string, user: User, droits: string[]): void {
    this._token.set(token);
    this._user.set(user);
    this._droits.set(droits ?? []);

    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    localStorage.setItem(DROITS_KEY, JSON.stringify(droits ?? []));
  }

  private clearSession(): void {
    this._token.set(null);
    this._user.set(null);
    this._droits.set([]);

    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(DROITS_KEY);
  }

  private readStorage(key: string): string | null {
    try {
      return localStorage.getItem(key);
    } catch {
      return null;
    }
  }

  private readJson<T>(key: string): T | null {
    const raw = this.readStorage(key);

    if (!raw) {
      return null;
    }

    try {
      return JSON.parse(raw) as T;
    } catch {
      return null;
    }
  }
}
