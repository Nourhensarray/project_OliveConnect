import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CarteEnvironsResponse, VergerCartePublique } from '../models/carte.model';
import {
  VarieteResponse,
  VergerCarteResponse,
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

  listerVergersPourCarte(page = 0, size = 500): Observable<VergerCarteResponse[]> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<VergerCarteResponse[]>(`${this.vergersUrl}/carte`, { params });
  }

  listerPositionsCartePublique(statut?: string, variete?: string): Observable<VergerCartePublique[]> {
    let params = new HttpParams();
    if (statut) params = params.set('statut', statut);
    if (variete?.trim()) params = params.set('variete', variete.trim());
    return this.http.get<VergerCartePublique[]>(`${this.vergersUrl}/carte/publique`, { params });
  }

  listerEnvirons(latitude: number, longitude: number, rayonKm: number): Observable<CarteEnvironsResponse> {
    const params = new HttpParams()
      .set('latitude', latitude)
      .set('longitude', longitude)
      .set('rayonKm', rayonKm);
    return this.http.get<CarteEnvironsResponse>(`${this.vergersUrl}/carte/environs`, { params });
  }
}
