import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CollecteResponse,
  CollecteUpdateRequest,
  SaisieRequest,
  StatutCollecte,
} from '../models/collecte.model';
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class CollecteService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly baseUrl = 'http://localhost:8081/api/collectes';

  listerCollectes(statut?: StatutCollecte): Observable<CollecteResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<CollecteResponse[]>(this.baseUrl, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  listerMesCollectes(): Observable<CollecteResponse[]> {
    return this.http.get<CollecteResponse[]>(`${this.baseUrl}/mes-collectes`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  modifierCollecte(id: string, payload: CollecteUpdateRequest): Observable<CollecteResponse> {
    return this.http.put<CollecteResponse>(`${this.baseUrl}/${id}`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  annulerCollecte(id: string): Observable<CollecteResponse> {
    return this.http.patch<CollecteResponse>(
      `${this.baseUrl}/${id}/annuler`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  ajouterSaisie(collecteId: string, payload: SaisieRequest): Observable<CollecteResponse> {
    return this.http.post<CollecteResponse>(`${this.baseUrl}/${collecteId}/saisies`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }
}
