import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AffectationRequest,
  ChefEquipeOption,
  PressoirResponse,
  RessourceResponse,
  StatutTournee,
  TourneeCreateRequest,
  TourneeResponse,
} from '../models/tournee.model';
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class TourneeService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly baseUrl = 'http://localhost:8081/api';

  listerTournees(statut?: StatutTournee): Observable<TourneeResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<TourneeResponse[]>(`${this.baseUrl}/tournees`, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  planifierTournee(payload: TourneeCreateRequest): Observable<TourneeResponse> {
    return this.http.post<TourneeResponse>(`${this.baseUrl}/tournees`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  annulerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(
      `${this.baseUrl}/tournees/${id}/annuler`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  listerChefsEquipe(): Observable<ChefEquipeOption[]> {
    return this.http.get<ChefEquipeOption[]>(`${this.baseUrl}/tournees/chefs-equipe`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  listerPressoirs(): Observable<PressoirResponse[]> {
    return this.http.get<PressoirResponse[]>(`${this.baseUrl}/pressoirs`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  listerRessourcesDisponibles(): Observable<RessourceResponse[]> {
    return this.http.get<RessourceResponse[]>(`${this.baseUrl}/ressources`, {
      params: new HttpParams().set('etat', 'DISPONIBLE'),
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  listerMesTournees(aujourdhui?: boolean): Observable<TourneeResponse[]> {
    let params = new HttpParams();
    if (aujourdhui !== undefined) {
      params = params.set('aujourdhui', String(aujourdhui));
    }
    return this.http.get<TourneeResponse[]>(`${this.baseUrl}/tournees/mes-tournees`, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  demarrerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(
      `${this.baseUrl}/tournees/${id}/demarrer`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  terminerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(
      `${this.baseUrl}/tournees/${id}/terminer`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  ajouterAffectation(tourneeId: string, payload: AffectationRequest): Observable<TourneeResponse> {
    return this.http.post<TourneeResponse>(
      `${this.baseUrl}/tournees/${tourneeId}/affectations`,
      payload,
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  retirerAffectation(tourneeId: string, affectationId: string): Observable<TourneeResponse> {
    return this.http.delete<TourneeResponse>(
      `${this.baseUrl}/tournees/${tourneeId}/affectations/${affectationId}`,
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }
}
