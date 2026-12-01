import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { NotificationResponse } from '../models/notification.model';
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly baseUrl = 'http://localhost:8081/api/notifications';

  mesNotifications(): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(this.baseUrl, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  marquerCommeLue(id: string): Observable<NotificationResponse> {
    return this.http.patch<NotificationResponse>(
      `${this.baseUrl}/${id}/lue`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }
}
