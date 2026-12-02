import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AlerteCreateRequest,
  AlerteResponse,
  StatutAlerte,
} from '../models/alerte.model';
import { CollecteResponse } from '../models/collecte.model';

@Injectable({
  providedIn: 'root',
})
export class AlerteService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/alertes';

  signalerAlerte(payload: AlerteCreateRequest): Observable<AlerteResponse> {
    return this.http.post<AlerteResponse>(this.baseUrl, payload);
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

  cloturer(id: string): Observable<AlerteResponse> {
    return this.http.patch<AlerteResponse>(`${this.baseUrl}/${id}/cloturer`, {});
  }
}
