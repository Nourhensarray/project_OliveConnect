import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

interface Capacite { id:string; pressoirId:string; dateApplication:string; dateMaj:string; capaciteDisponible:number; source:string; }
interface BenneAttendue { tourneeId:string; codeTournee:string; benneId:string; codeBenne:string; capaciteMax:number; }
interface Reception { id:string; tourneeId:string; codeTournee:string; codeBenne:string; dateReception:string; poidsNet:number; quantiteChargee:number; qualite:string; acidite:number|null; tauxRemplissage:number|null; ecartDeclare:number|null; ecartImportant:boolean; }
@Component({
  selector: 'app-capacites-pressoir',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <main class="page">
      <span class="badge">Responsable du pressoir</span>
      <h1>Réceptions et capacité</h1>
      <p>Enregistrez les pesées des bennes de vos tournées et indiquez la capacité de traitement de votre pressoir.</p>

      <section class="card reception-card">
        <div class="section-title">
          <div><h2>Poids et qualité à la réception</h2><p>Seules les bennes affectées à une tournée démarrée ou terminée sont proposées.</p></div>
          <button type="button" class="secondary" (click)="chargerReceptions()">Actualiser</button>
        </div>
        @if (receptionMessage()) { <p class="success" role="status">{{ receptionMessage() }}</p> }
        @if (receptionErreur()) { <p class="error" role="alert">{{ receptionErreur() }}</p> }
        @if (chargementReceptions()) {
          <p>Chargement des bennes attendues…</p>
        } @else if (bennes().length === 0) {
          <p class="empty">Aucune benne n’attend sa réception. Une benne affectée à une tournée démarrée ou terminée apparaîtra ici.</p>
        } @else {
          <form class="receipt-form" (ngSubmit)="enregistrerReception()" #receptionForm="ngForm">
            <label>Tournée et benne *
              <select name="benneAttendue" required [(ngModel)]="benneSelectionnee">
                <option value="">Choisir une benne attendue</option>
                @for (b of bennes(); track cle(b)) { <option [value]="cle(b)">{{ b.codeTournee }} · {{ b.codeBenne }} ({{ b.capaciteMax }} kg)</option> }
              </select>
            </label>
            <label>Quantité annoncée pour cette benne (kg) *<input name="quantiteChargee" type="number" min="0.01" step="0.01" required [(ngModel)]="quantiteChargee" /></label>
            <label>Poids pesé (kg) *<input name="poidsNet" type="number" min="0.01" step="0.01" required [(ngModel)]="poidsNet" /></label>
            <label>Qualité des olives *<select name="qualite" required [(ngModel)]="qualite"><option value="">Choisir une qualité</option><option value="EXTRA">Extra</option><option value="BONNE">Bonne</option><option value="MOYENNE">Moyenne</option><option value="DEFECTUEUSE">Défectueuse</option></select></label>
            <label>Acidité (facultative)<input name="acidite" type="number" min="0" step="0.01" [(ngModel)]="acidite" /></label>
            <button type="submit" [disabled]="receptionForm.invalid || enregistrementReception()">{{ enregistrementReception() ? 'Enregistrement…' : 'Confirmer la réception' }}</button>
          </form>
        }
        <div class="history">
          <h3>Dernières réceptions</h3>
          @for (r of receptions(); track r.id) {
            <article class="history-row">
              <div><strong>{{ r.codeBenne }}</strong> · {{ r.codeTournee || 'Tournée' }}<small>{{ r.dateReception | date:'dd/MM/yyyy HH:mm' }} · Qualité : {{ r.qualite }}</small></div>
              <div class="history-values"><strong>{{ r.poidsNet | number:'1.0-2' }} kg</strong><small>Remplissage : {{ (r.tauxRemplissage || 0) * 100 | number:'1.0-1' }} % · Écart : {{ r.ecartDeclare | number:'1.0-2' }} kg</small></div>
            </article>
            @if (r.ecartImportant) { <p class="warning">Écart de pesée important : le responsable de collecte a été notifié.</p> }
          } @empty { <p class="empty">Aucune réception enregistrée pour ce pressoir.</p> }
        </div>
      </section>

      <h2 class="capacity-heading">Capacité de traitement</h2>
      <p>Cette capacité concerne uniquement le pressoir associé à votre compte.</p>
      @if (message()) { <p class="success">{{ message() }}</p> }
      @if (erreur()) { <p class="error" role="alert">{{ erreur() }}</p> }
      <section class="card capacity-card">
        <label>Date d’application <input type="date" [(ngModel)]="date" /></label>
        <label>Capacité disponible (kg) <input type="number" min="0" [(ngModel)]="valeur" /></label>
        <button (click)="enregistrer()">Enregistrer</button>
      </section>
      <section class="card history">
        <h2>Historique des capacités</h2>
        @for (c of capacites(); track c.id) { <p>{{ c.dateApplication | date:'dd/MM/yyyy' }} · {{ c.capaciteDisponible }} kg · mise à jour {{ c.dateMaj | date:'dd/MM/yyyy HH:mm' }}</p> }
        @empty { <p>Aucune capacité enregistrée.</p> }
      </section>
    </main>
  `,
  styles: [`:host{display:block;color:#173020}.page{max-width:950px;margin:auto;padding:1.2rem}.badge{background:#e0ead4;border-radius:20px;padding:.3rem .8rem;font-weight:700}.card{background:white;border:1px solid #dce4d0;border-radius:14px;padding:1.2rem;margin:1rem 0}.section-title{display:flex;justify-content:space-between;align-items:center;gap:1rem}.section-title h2,.history h3,.capacity-heading{margin:.2rem 0 .45rem;color:#173020}.section-title p{margin:.25rem 0 1rem;color:#536456}.receipt-form{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1rem;margin:1rem 0 1.5rem}label{display:grid;gap:.4rem;font-weight:600}input,select{width:100%;box-sizing:border-box;padding:.7rem;border:1px solid #cbd5c0;border-radius:8px;font:inherit}button{padding:.7rem 1rem;background:#315a33;color:white;border:0;border-radius:8px;font:inherit;font-weight:700;cursor:pointer}button:disabled{opacity:.55;cursor:not-allowed}.secondary{background:white;color:#173020;border:1px solid #cbd5c0}.capacity-card{display:flex;flex-wrap:wrap;align-items:end;gap:1rem}.capacity-card label{flex:1;min-width:220px}.history{margin-top:1.5rem}.history-row{display:flex;justify-content:space-between;gap:1rem;padding:.85rem 0;border-bottom:1px solid #e6ebe2}.history-row small{display:block;color:#627064;margin-top:.25rem}.history-values{text-align:right}.success{color:#285c31}.error{color:#a21d18}.warning{margin:.4rem 0;padding:.6rem .8rem;background:#fff5df;color:#845500;border-radius:8px}.empty{color:#617064;padding:.5rem 0}@media(max-width:640px){.receipt-form{grid-template-columns:1fr}.section-title,.history-row{align-items:flex-start;flex-direction:column}.history-values{text-align:left}}`],
})
export class CapacitesPressoirComponent implements OnInit{
private readonly http=inject(HttpClient);readonly capacites=signal<Capacite[]>([]);readonly erreur=signal<string|null>(null);readonly message=signal<string|null>(null);readonly bennes=signal<BenneAttendue[]>([]);readonly receptions=signal<Reception[]>([]);readonly receptionErreur=signal<string|null>(null);readonly receptionMessage=signal<string|null>(null);readonly chargementReceptions=signal(false);readonly enregistrementReception=signal(false);date=new Date().toISOString().slice(0,10);valeur=0;benneSelectionnee='';poidsNet:number|null=null;quantiteChargee:number|null=null;qualite='';acidite:number|null=null;
ngOnInit(){this.charger();this.chargerReceptions()} charger(){this.http.get<Capacite[]>('/api/pressoirs/capacites').subscribe({next:x=>this.capacites.set(x),error:e=>this.erreur.set(e?.error?.message||'Impossible de charger les capacités.')})}
cle(b:BenneAttendue){return `${b.tourneeId}:${b.benneId}`} chargerReceptions(){this.chargementReceptions.set(true);this.receptionErreur.set(null);this.http.get<BenneAttendue[]>('/api/pressoirs/receptions/attendues').subscribe({next:x=>{this.bennes.set(x);if(this.benneSelectionnee&&!x.some(b=>this.cle(b)===this.benneSelectionnee))this.benneSelectionnee='';this.chargementReceptions.set(false)},error:e=>{this.receptionErreur.set(e?.error?.message||'Impossible de charger les bennes attendues.');this.chargementReceptions.set(false)}});this.http.get<Reception[]>('/api/pressoirs/receptions').subscribe({next:x=>this.receptions.set(x),error:e=>this.receptionErreur.set(e?.error?.message||'Impossible de charger les réceptions.')})}
enregistrerReception(){this.receptionErreur.set(null);this.receptionMessage.set(null);const benne=this.bennes().find(b=>this.cle(b)===this.benneSelectionnee);if(!benne||!this.poidsNet||!this.quantiteChargee||!this.qualite.trim()){this.receptionErreur.set('Choisissez une benne et renseignez les quantités et la qualité.');return}this.enregistrementReception.set(true);this.http.post<Reception>('/api/pressoirs/receptions',{tourneeId:benne.tourneeId,benneId:benne.benneId,poidsNet:Number(this.poidsNet),quantiteChargee:Number(this.quantiteChargee),qualite:this.qualite.trim(),acidite:this.acidite===null?null:Number(this.acidite)}).subscribe({next:r=>{this.receptionMessage.set(r.ecartImportant?'Réception enregistrée. Un écart important a été signalé au responsable de collecte.':'Réception enregistrée. Le taux de remplissage a été calculé.');this.poidsNet=null;this.quantiteChargee=null;this.qualite='';this.acidite=null;this.enregistrementReception.set(false);this.chargerReceptions()},error:e=>{this.receptionErreur.set(e?.error?.message||'Enregistrement de la réception impossible.');this.enregistrementReception.set(false)}})}
enregistrer(){this.message.set(null);this.http.put<Capacite>('/api/pressoirs/capacites',{dateApplication:new Date(this.date+'T00:00:00Z').toISOString(),capaciteDisponible:Number(this.valeur)}).subscribe({next:()=>{this.message.set('Capacité enregistrée.');this.charger()},error:e=>this.erreur.set(e?.error?.message||'Enregistrement impossible.')})}
}
