import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { tap } from 'rxjs/operators';
import {
  AlerteCreateRequest,
  AlerteResponse,
  StatutAlerte,
} from '../models/alerte.model';
import { CollecteResponse } from '../models/collecte.model';

const ALERT_OUTBOX_KEY = 'oliveconnect_alert_outbox_v1';

@Injectable({
  providedIn: 'root',
})
export class AlerteService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/alertes';

  signalerAlerte(payload: AlerteCreateRequest): Observable<AlerteResponse> {
    const request = { ...payload, clientRequestId: payload.clientRequestId || this.createRequestId() };
    const outbox = this.readOutbox();
    const remaining = outbox.filter(item => item.clientRequestId !== request.clientRequestId);
    try { localStorage.setItem(ALERT_OUTBOX_KEY, JSON.stringify([...remaining, request])); } catch { /* browser storage may be disabled */ }
    return this.http.post<AlerteResponse>(this.baseUrl, request).pipe(
      tap(() => this.removeFromOutbox(request.clientRequestId)),
    );
  }

  enAttenteHorsLigne(): AlerteCreateRequest[] { return this.readOutbox(); }

  synchroniserEnAttente(): Observable<AlerteResponse[]> {
    const pending = this.readOutbox();
    return new Observable<AlerteResponse[]>(subscriber => {
      const results: AlerteResponse[] = [];
      const sendNext = (index: number): void => {
        if (index >= pending.length) { subscriber.next(results); subscriber.complete(); return; }
        const item = pending[index];
        this.http.post<AlerteResponse>(this.baseUrl, item).subscribe({
          next: response => { this.removeFromOutbox(item.clientRequestId); results.push(response); sendNext(index + 1); },
          error: error => { subscriber.error(error); },
        });
      };
      sendNext(0);
    });
  }

  listerMesAlertes(): Observable<AlerteResponse[]> {
    return this.http.get<AlerteResponse[]>(`${this.baseUrl}/mes-alertes`);
  }

  listerAlertes(statut?: StatutAlerte): Observable<AlerteResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<AlerteResponse[]>(this.baseUrl, { params });
  }

  prendreEnCharge(id: string): Observable<AlerteResponse> {
    return this.http.patch<AlerteResponse>(`${this.baseUrl}/${id}/prendre-en-charge`, {});
  }

  genererCollecteUrgente(id: string): Observable<CollecteResponse> {
    return this.http.post<CollecteResponse>(`${this.baseUrl}/${id}/collecte-urgente`, {});
  }

  marquerTraitee(id: string): Observable<AlerteResponse> {
    return this.http.patch<AlerteResponse>(`${this.baseUrl}/${id}/traiter`, {});
  }

  cloturer(id: string): Observable<AlerteResponse> {
    return this.http.patch<AlerteResponse>(`${this.baseUrl}/${id}/cloturer`, {});
  }

  private readOutbox(): AlerteCreateRequest[] {
    try { return JSON.parse(localStorage.getItem(ALERT_OUTBOX_KEY) ?? '[]') as AlerteCreateRequest[]; }
    catch { return []; }
  }

  private removeFromOutbox(id: string): void {
    try { localStorage.setItem(ALERT_OUTBOX_KEY, JSON.stringify(this.readOutbox().filter(item => item.clientRequestId !== id))); }
    catch { /* retry remains unavailable when browser storage is disabled */ }
  }

  private createRequestId(): string {
    return globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  }
}
