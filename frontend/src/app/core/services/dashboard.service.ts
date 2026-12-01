import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreateVergerRequest,
  DashboardData,
  PerformanceDashboardData,
  Verger,
} from '../models/auth.models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  getDashboard(): Observable<DashboardData> {
    return this.http.get<DashboardData>('/api/dashboard');
  }

  getPerformances(dateDebut?: string, dateFin?: string): Observable<PerformanceDashboardData> {
    let params = new HttpParams();
    if (dateDebut) {
      params = params.set('dateDebut', new Date(dateDebut + 'T00:00:00Z').toISOString());
    }
    if (dateFin) {
      params = params.set('dateFin', new Date(dateFin + 'T23:59:59Z').toISOString());
    }
    return this.http.get<PerformanceDashboardData>('/api/performances', { params });
  }

  recalculerIndicateurs(dateDebut?: string, dateFin?: string): Observable<{ indicateursEnregistres: number }> {
    let params = new HttpParams();
    if (dateDebut) {
      params = params.set('dateDebut', new Date(dateDebut + 'T00:00:00Z').toISOString());
    }
    if (dateFin) {
      params = params.set('dateFin', new Date(dateFin + 'T23:59:59Z').toISOString());
    }
    return this.http.post<{ indicateursEnregistres: number }>('/api/performances/recalculer', {}, { params });
  }

  getVergers(): Observable<Verger[]> {
    return this.http.get<Verger[]>('/api/vergers');
  }

  createVerger(payload: CreateVergerRequest): Observable<Verger> {
    return this.http.post<Verger>('/api/vergers', payload);
  }
}
