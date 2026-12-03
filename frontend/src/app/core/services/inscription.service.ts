import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  DemandeInscription,
  RefuserDemandeInscriptionPayload,
  StatutInscription,
  ValiderDemandeInscriptionPayload,
} from '../models/inscription.model';

@Injectable({ providedIn: 'root' })
export class InscriptionService {
  private readonly http = inject(HttpClient);

  lister(statut?: StatutInscription): Observable<DemandeInscription[]> {
    let params = new HttpParams();
    if (statut) params = params.set('statut', statut);
    return this.http.get<DemandeInscription[]>('/api/inscriptions', { params });
  }

  valider(id: string, payload: ValiderDemandeInscriptionPayload): Observable<DemandeInscription> {
    return this.http.patch<DemandeInscription>(`/api/inscriptions/${id}/valider`, payload);
  }

  refuser(id: string, payload: RefuserDemandeInscriptionPayload): Observable<DemandeInscription> {
    return this.http.patch<DemandeInscription>(`/api/inscriptions/${id}/refuser`, payload);
  }
}
