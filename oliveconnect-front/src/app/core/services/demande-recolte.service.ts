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
import { DevAuthService } from './dev-auth.service';

@Injectable({
  providedIn: 'root',
})
export class DemandeRecolteService {
  private readonly http = inject(HttpClient);
  private readonly devAuth = inject(DevAuthService);
  private readonly baseUrl = 'http://localhost:8081/api/demandes-recolte';

  listerMesVergersActifs(): Observable<VergerOption[]> {
    return this.http.get<VergerOption[]>(`${this.baseUrl}/mes-vergers`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  listerMesDemandes(): Observable<DemandeRecolteResponse[]> {
    return this.http.get<DemandeRecolteResponse[]>(`${this.baseUrl}/mes-demandes`, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  declarerRecolte(payload: DemandeRecolteCreateRequest): Observable<DemandeRecolteResponse> {
    return this.http.post<DemandeRecolteResponse>(this.baseUrl, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  modifierDemande(
    id: string,
    payload: DemandeRecolteUpdateRequest
  ): Observable<DemandeRecolteResponse> {
    return this.http.put<DemandeRecolteResponse>(`${this.baseUrl}/${id}`, payload, {
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  annulerDemande(id: string): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(
      `${this.baseUrl}/${id}/annuler`,
      {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  listerDemandesPourResponsable(statut?: StatutDemande): Observable<DemandeRecolteResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.http.get<DemandeRecolteResponse[]>(this.baseUrl, {
      params,
      headers: this.devAuth.getAuthHeaders(),
      withCredentials: true,
    });
  }

  validerDemande(
    id: string,
    payload?: DemandeValidationRequest
  ): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(
      `${this.baseUrl}/${id}/valider`,
      payload ?? {},
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }

  refuserDemande(id: string, payload: DemandeRefusRequest): Observable<DemandeRecolteResponse> {
    return this.http.patch<DemandeRecolteResponse>(
      `${this.baseUrl}/${id}/refuser`,
      payload,
      {
        headers: this.devAuth.getAuthHeaders(),
        withCredentials: true,
      }
    );
  }
}
