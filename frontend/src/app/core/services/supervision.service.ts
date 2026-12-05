import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface BackupInfo {
  fileName: string;
  sizeBytes: number;
  createdAt: string;
}

export interface SupervisionStatus {
  checkedAt: string;
  mongodbAvailable: boolean;
  backupDirectoryAvailable: boolean;
  backupCount: number;
  freeBytes: number;
  backups: BackupInfo[];
}

@Injectable({ providedIn: 'root' })
export class SupervisionService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/admin/supervision';

  status(): Observable<SupervisionStatus> { return this.http.get<SupervisionStatus>(this.base); }
  createBackup(): Observable<BackupInfo> { return this.http.post<BackupInfo>(`${this.base}/sauvegardes`, {}); }
}
