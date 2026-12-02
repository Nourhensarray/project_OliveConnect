import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  DemandeRecolteCreateRequest,
  DemandeRecolteResponse,
  DemandeRecolteUpdateRequest,
  DemandeRefusRequest,
  DemandeValidationRequest,
  StatutDemande,
  VergerOption,
} from '../models/demande-recolte.model';

@Injectable({
  providedIn: 'root',
})
export class DemandeRecolteService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/demandes-recolte';

  listerMesVergersActifs(): Observable<VergerOption[]> {
    return this.http.get<VergerOption[]>(`${this.baseUrl}/mes-vergers`);
  }

  listerMesDemandes(): Observable<DemandeRecolteResponse[]> {
    return this.http.get<DemandeRecolteResponse[]>(`${this.baseUrl}/mes-demandes`);
  }

  declarerRecolte(payload: DemandeRecolteCreateRequest): Observable<DemandeRecolteResponse> {
    return this.http.post<DemandeRecolteResponse>(this.baseUrl, payload);
  }

  modifierDemande(
    id: string,
    payload: DemandeRecolteUpdateRequest
  ): Observable<DemandeRecolteResponse> {
    return this.http.put<DemandeRecolteResponse>(`${this.baseUrl}/${id}`, payload);
  }

  annulerDemande(id: string): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(`${this.baseUrl}/${id}/annuler`, {});
  }

  listerDemandesPourResponsable(statut?: StatutDemande): Observable<DemandeRecolteResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<DemandeRecolteResponse[]>(this.baseUrl, { params });
  }

  validerDemande(
    id: string,
    payload?: DemandeValidationRequest
  ): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(
      `${this.baseUrl}/${id}/valider`,
      payload ?? {}
    );
  }

  refuserDemande(id: string, payload: DemandeRefusRequest): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(`${this.baseUrl}/${id}/refuser`, payload);
  }
}
