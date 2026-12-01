import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { CreateDroitRequest, Droit, RoleConfig, RoleName } from '../models/auth.models';

@Injectable({ providedIn: 'root' })
export class RoleService {
  private readonly http = inject(HttpClient);

  getAllRoles(): Observable<RoleConfig[]> {
    return this.http.get<RoleConfig[]>('/api/roles');
  }

  getAllDroits(): Observable<Droit[]> {
    return this.http.get<Droit[]>('/api/droits');
  }

  createDroit(payload: CreateDroitRequest): Observable<Droit> {
    return this.http.post<Droit>('/api/droits', payload);
  }

  updateRole(nom: RoleName, libelle: string, droits: string[]): Observable<RoleConfig> {
    return this.http.put<RoleConfig>(`/api/roles/${nom}`, { libelle, droits });
  }
}
