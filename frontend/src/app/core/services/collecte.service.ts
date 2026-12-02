import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CollecteResponse,
  CollecteUpdateRequest,
  SaisieRequest,
  StatutCollecte,
} from '../models/collecte.model';

@Injectable({
  providedIn: 'root',
})
export class CollecteService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/collectes';

  listerCollectes(statut?: StatutCollecte): Observable<CollecteResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<CollecteResponse[]>(this.baseUrl, { params });
  }

  listerMesCollectes(): Observable<CollecteResponse[]> {
    return this.http.get<CollecteResponse[]>(`${this.baseUrl}/mes-collectes`);
  }

  modifierCollecte(id: string, payload: CollecteUpdateRequest): Observable<CollecteResponse> {
    return this.http.put<CollecteResponse>(`${this.baseUrl}/${id}`, payload);
  }

  annulerCollecte(id: string): Observable<CollecteResponse> {
    return this.http.patch<CollecteResponse>(`${this.baseUrl}/${id}/annuler`, {});
  }

  ajouterSaisie(collecteId: string, payload: SaisieRequest): Observable<CollecteResponse> {
    return this.http.post<CollecteResponse>(`${this.baseUrl}/${collecteId}/saisies`, payload);
  }
}
