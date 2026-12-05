import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { BackupInfo, SupervisionService, SupervisionStatus } from '../core/services/supervision.service';

@Component({
  selector: 'app-supervision',
  standalone: true,
  imports: [DatePipe, DecimalPipe],
  template: `<main class="page">
    <span class="badge">Administration</span>
    <h1>Supervision et sauvegardes</h1>
    <p class="intro">Vérifiez la disponibilité de MongoDB et créez une sauvegarde du serveur.</p>
    @if (error()) { <p class="message error" role="alert">{{ error() }}</p> }
    @if (message()) { <p class="message success" role="status">{{ message() }}</p> }
    <section class="card">
      <div class="actions"><h2>État du service</h2><button class="secondary" (click)="refresh()">Actualiser</button></div>
      @if (status(); as state) {
        <p><span class="dot" [class.ok]="state.mongodbAvailable"></span>MongoDB : <strong>{{ state.mongodbAvailable ? 'Disponible' : 'Indisponible' }}</strong></p>
        <p><span class="dot" [class.ok]="state.backupDirectoryAvailable"></span>Dossier de sauvegarde : <strong>{{ state.backupDirectoryAvailable ? 'Disponible' : 'Indisponible' }}</strong></p>
        <p>Espace libre : <strong>{{ (state.freeBytes / 1073741824) | number:'1.1-2' }} Go</strong></p>
        <small>Vérifié le {{ state.checkedAt | date:'dd/MM/yyyy à HH:mm:ss' }}</small>
      } @else { <p>Chargement de l’état…</p> }
    </section>
    <section class="card">
      <div class="actions"><div><h2>Sauvegardes</h2><p>{{ status()?.backupCount ?? 0 }} sauvegarde(s) trouvée(s).</p></div>
        <button [disabled]="creating() || !status()?.mongodbAvailable || !status()?.backupDirectoryAvailable" (click)="create()">{{ creating() ? 'Création en cours…' : 'Créer une sauvegarde' }}</button>
      </div>
      <p class="note">La sauvegarde est stockée dans le dossier serveur configuré. Aucun chemin fourni par le navigateur n’est utilisé.</p>
      @for (backup of status()?.backups ?? []; track backup.fileName) {
        <article class="backup"><strong>{{ backup.fileName }}</strong><span>{{ (backup.sizeBytes / 1048576) | number:'1.1-2' }} Mo</span><time>{{ backup.createdAt | date:'dd/MM/yyyy HH:mm' }}</time></article>
      } @empty { <p>Aucune sauvegarde disponible.</p> }
    </section>
  </main>`,
  styles: [`:host{display:block;color:#173020;font-family:system-ui,sans-serif}.page{max-width:1100px;margin:auto;padding:1.5rem}.badge{background:#e0ead4;border-radius:20px;padding:.35rem .8rem;font-weight:700}.intro{color:#526357}.card{background:#fff;border:1px solid #dce4d0;border-radius:14px;padding:1.2rem;margin:1rem 0;box-shadow:0 2px 5px #1730200a}.card h2{margin:.2rem 0 .6rem}.actions{display:flex;justify-content:space-between;align-items:center;gap:1rem}.actions p{margin:.25rem 0}.dot{display:inline-block;width:.65rem;height:.65rem;border-radius:50%;background:#bd342c;margin-right:.5rem}.dot.ok{background:#38864b}button{padding:.65rem 1rem;border:0;border-radius:8px;background:#315a33;color:white;font-weight:700;cursor:pointer}button.secondary{background:#eef3e8;color:#173020;border:1px solid #cbd5c0}button:disabled{opacity:.55;cursor:not-allowed}.note,small{color:#667368}.backup{display:grid;grid-template-columns:minmax(0,1fr) 7rem 10rem;gap:1rem;padding:.85rem 0;border-top:1px solid #e5eade}.message{padding:.8rem 1rem;border-radius:8px}.error{background:#fff0f0;color:#9b1c1c}.success{background:#edf7ed;color:#245b2b}@media(max-width:650px){.backup{grid-template-columns:1fr;gap:.25rem}.actions{align-items:flex-start;flex-direction:column}}`],
})
export class SupervisionComponent implements OnInit {
  private readonly api = inject(SupervisionService);
  readonly status = signal<SupervisionStatus | null>(null);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly creating = signal(false);
  ngOnInit(): void { this.refresh(); }
  refresh(): void { this.error.set(null); this.api.status().subscribe({ next: (value) => this.status.set(value), error: () => this.error.set('Impossible de charger l’état du serveur.') }); }
  create(): void {
    this.creating.set(true); this.error.set(null); this.message.set(null);
    this.api.createBackup().subscribe({
      next: (backup: BackupInfo) => { this.creating.set(false); this.message.set(`Sauvegarde créée : ${backup.fileName}`); this.refresh(); },
      error: (e) => { this.creating.set(false); this.error.set(e?.error?.message || 'La création de la sauvegarde a échoué.'); },
    });
  }
}
