import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface ImportExecution {
  id: string; fichier: string; dateExecution: string; nbLignesLues: number; nbRejets: number; statut: 'SUCCES' | 'PARTIEL' | 'ECHEC';
}
export interface ImportReject { id: string; ligne: number; motif: string; contenuBrut: string; }
export interface ImportReferences { vergers: Array<{id:string;code:string;nom:string}>; pressoirs: Array<{id:string;code:string;nom:string}>; }

@Injectable({ providedIn: 'root' })
export class ImportService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/admin/imports';
  fichiers(): Observable<string[]> { return this.http.get<string[]>(`${this.base}/fichiers`); }
  historique(): Observable<ImportExecution[]> { return this.http.get<ImportExecution[]>(`${this.base}/historique`); }
  rejets(id: string): Observable<ImportReject[]> { return this.http.get<ImportReject[]>(`${this.base}/${id}/rejets`); }
  references(): Observable<ImportReferences> { return this.http.get<ImportReferences>(`${this.base}/references`); }
  referencesSaisie(): Observable<ImportReferences> { return this.http.get<ImportReferences>(`${this.base}/saisie/references`); }
  referencesSaisieLogistique(): Observable<ImportReferences> { return this.http.get<ImportReferences>(`${this.base}/saisie-logistique/references`); }
  lancer(cible: string, fichier: string): Observable<ImportExecution> { return this.http.post<ImportExecution>(`${this.base}/lancer`, { cible, fichier }); }
  configurer(cible: string, fichier: string, periodicite: string, actif: boolean): Observable<unknown> { return this.http.put(`${this.base}/parametres`, { cible, fichier, periodicite, actif }); }
  saisir(cible: string, ligne: object): Observable<ImportExecution> { return this.http.post<ImportExecution>(`${this.base}/saisie/${cible}`, ligne); }
  saisirLogistique(cible: string, ligne: object): Observable<ImportExecution> { return this.http.post<ImportExecution>(`${this.base}/saisie-logistique/${cible}`, ligne); }
}
