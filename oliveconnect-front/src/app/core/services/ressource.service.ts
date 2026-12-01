import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CalendrierSlotResponse,
  DisponibiliteRessourceResponse,
  EtatRessource,
  RessourceResponse,
  RessourceSaveRequest,
  TypeRessource,
} from '../models/tournee.model';
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class RessourceService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly baseUrl = 'http://localhost:8081/api/ressources';

  listerRessources(etat?: EtatRessource, type?: TypeRessource): Observable<RessourceResponse[]> {
    let params = new HttpParams();
    if (etat) {
      params = params.set('etat', etat);
    }
    if (type) {
      params = params.set('type', type);
    }
    return this.http.get<RessourceResponse[]>(this.baseUrl, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  creerRessource(payload: RessourceSaveRequest): Observable<RessourceResponse> {
    return this.http.post<RessourceResponse>(this.baseUrl, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  modifierRessource(id: string, payload: RessourceSaveRequest): Observable<RessourceResponse> {
    return this.http.put<RessourceResponse>(`${this.baseUrl}/${id}`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  annulerRessource(id: string): Observable<RessourceResponse> {
    return this.http.patch<RessourceResponse>(
      `${this.baseUrl}/${id}/annuler`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  consulterCalendrier(
    id: string,
    debut?: string,
    fin?: string
  ): Observable<CalendrierSlotResponse[]> {
    let params = new HttpParams();
    if (debut) {
      params = params.set('debut', debut);
    }
    if (fin) {
      params = params.set('fin', fin);
    }
    return this.http.get<CalendrierSlotResponse[]>(`${this.baseUrl}/${id}/calendrier`, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  verifierDisponibilite(
    id: string,
    debut: string,
    fin: string,
    quantite = 1
  ): Observable<DisponibiliteRessourceResponse> {
    const params = new HttpParams()
      .set('debut', debut)
      .set('fin', fin)
      .set('quantite', String(quantite));
    return this.http.get<DisponibiliteRessourceResponse>(`${this.baseUrl}/${id}/disponibilite`, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }
}
