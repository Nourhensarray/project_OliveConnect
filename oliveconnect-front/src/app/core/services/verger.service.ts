import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  VarieteResponse,
  VergerResponse,
  VergerSaveRequest,
} from '../models/verger.model';
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class VergerService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly vergersUrl = 'http://localhost:8081/api/vergers';
  private readonly varietesUrl = 'http://localhost:8081/api/varietes';

  listerMesVergers(actif?: boolean): Observable<VergerResponse[]> {
    let params = new HttpParams();
    if (actif !== undefined) {
      params = params.set('actif', String(actif));
    }
    return this.http.get<VergerResponse[]>(this.vergersUrl, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  consulterVerger(id: string): Observable<VergerResponse> {
    return this.http.get<VergerResponse>(`${this.vergersUrl}/${id}`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  creerVerger(payload: VergerSaveRequest): Observable<VergerResponse> {
    return this.http.post<VergerResponse>(this.vergersUrl, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  modifierVerger(id: string, payload: VergerSaveRequest): Observable<VergerResponse> {
    return this.http.put<VergerResponse>(`${this.vergersUrl}/${id}`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  annulerVerger(id: string): Observable<VergerResponse> {
    return this.http.patch<VergerResponse>(
      `${this.vergersUrl}/${id}/annuler`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  listerVarietes(): Observable<VarieteResponse[]> {
    return this.http.get<VarieteResponse[]>(this.varietesUrl, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }
}
