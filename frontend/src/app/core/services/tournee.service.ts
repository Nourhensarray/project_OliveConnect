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

@Injectable({
  providedIn: 'root',
})
export class TourneeService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api';

  listerTournees(statut?: StatutTournee): Observable<TourneeResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<TourneeResponse[]>(`${this.baseUrl}/tournees`, { params });
  }

  planifierTournee(payload: TourneeCreateRequest): Observable<TourneeResponse> {
    return this.http.post<TourneeResponse>(`${this.baseUrl}/tournees`, payload);
  }

  annulerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(`${this.baseUrl}/tournees/${id}/annuler`, {});
  }

  listerChefsEquipe(): Observable<ChefEquipeOption[]> {
    return this.http.get<ChefEquipeOption[]>(`${this.baseUrl}/tournees/chefs-equipe`);
  }

  listerPressoirs(): Observable<PressoirResponse[]> {
    return this.http.get<PressoirResponse[]>(`${this.baseUrl}/pressoirs`);
  }

  listerRessourcesDisponibles(): Observable<RessourceResponse[]> {
    return this.http.get<RessourceResponse[]>(`${this.baseUrl}/ressources`, {
      params: new HttpParams().set('etat', 'DISPONIBLE'),
    });
  }

  listerMesTournees(aujourdhui?: boolean): Observable<TourneeResponse[]> {
    let params = new HttpParams();
    if (aujourdhui !== undefined) {
      params = params.set('aujourdhui', String(aujourdhui));
    }
    return this.http.get<TourneeResponse[]>(`${this.baseUrl}/tournees/mes-tournees`, { params });
  }

  demarrerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(`${this.baseUrl}/tournees/${id}/demarrer`, {});
  }

  terminerTournee(id: string): Observable<TourneeResponse> {
    return this.http.patch<TourneeResponse>(`${this.baseUrl}/tournees/${id}/terminer`, {});
  }

  ajouterAffectation(tourneeId: string, payload: AffectationRequest): Observable<TourneeResponse> {
    return this.http.post<TourneeResponse>(
      `${this.baseUrl}/tournees/${tourneeId}/affectations`,
      payload
    );
  }

  retirerAffectation(tourneeId: string, affectationId: string): Observable<TourneeResponse> {
    return this.http.delete<TourneeResponse>(
      `${this.baseUrl}/tournees/${tourneeId}/affectations/${affectationId}`
    );
  }
}
