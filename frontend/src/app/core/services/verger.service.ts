import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  VarieteResponse,
  VergerResponse,
  VergerSaveRequest,
} from '../models/verger.model';

@Injectable({
  providedIn: 'root',
})
export class VergerService {
  private readonly http = inject(HttpClient);
  private readonly vergersUrl = '/api/vergers';
  private readonly varietesUrl = '/api/varietes';

  listerMesVergers(actif?: boolean): Observable<VergerResponse[]> {
    let params = new HttpParams();
    if (actif !== undefined) {
      params = params.set('actif', String(actif));
    }
    return this.http.get<VergerResponse[]>(this.vergersUrl, { params });
  }

  consulterVerger(id: string): Observable<VergerResponse> {
    return this.http.get<VergerResponse>(`${this.vergersUrl}/${id}`);
  }

  creerVerger(payload: VergerSaveRequest): Observable<VergerResponse> {
    return this.http.post<VergerResponse>(this.vergersUrl, payload);
  }

  modifierVerger(id: string, payload: VergerSaveRequest): Observable<VergerResponse> {
    return this.http.put<VergerResponse>(`${this.vergersUrl}/${id}`, payload);
  }

  annulerVerger(id: string): Observable<VergerResponse> {
    return this.http.patch<VergerResponse>(`${this.vergersUrl}/${id}/annuler`, {});
  }

  listerVarietes(): Observable<VarieteResponse[]> {
    return this.http.get<VarieteResponse[]>(this.varietesUrl);
  }

  listerVergersPourCarte(): Observable<VergerResponse[]> {
    return this.http.get<VergerResponse[]>(`${this.vergersUrl}/carte`);
  }
}
