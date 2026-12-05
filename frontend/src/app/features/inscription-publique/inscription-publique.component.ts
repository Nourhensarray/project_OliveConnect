import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { InscriptionService } from '../../core/services/inscription.service';

@Component({
  selector: 'app-inscription-publique', standalone: true, imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="public-page">
      <aside class="public-visual">
        <span class="public-visual-kicker">Zaytouna · Filière oléicole</span>
        <div><h2>Votre exploitation a sa place ici.</h2><p>Envoyez votre demande d’accès. Elle sera étudiée par l’équipe d’administration.</p></div>
        <span class="public-visual-caption">Un espace pour mieux suivre la saison.</span>
      </aside>
      <section class="card public-card">
      <a class="back-link" routerLink="/login">← Retour à la connexion</a>
      <a class="public-brand" routerLink="/" aria-label="Accueil Zaytouna"><img class="public-brand-mark" src="/images/zaytouna-logo.jpg" alt="" /><span>Zaytouna<small>La filière, en mouvement</small></span></a>
      <h1>Demande d’inscription agriculteur</h1>
      <p>Un administrateur examinera votre demande avant la création du compte.</p>
      @if (message()) { <div class="alert alert-success" role="status">{{ message() }}</div> }
      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
      @if (!message()) { <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Prénom *<input formControlName="prenom" autocomplete="given-name"></label>
        <label>Nom *<input formControlName="nom" autocomplete="family-name"></label>
        <label>Email *<input type="email" formControlName="email" autocomplete="email"></label>
        <label>Téléphone<input type="tel" formControlName="telephone" autocomplete="tel"></label>
        <label>Adresse du verger *<textarea formControlName="adresseVerger" rows="3"></textarea></label>
        <button type="submit" [disabled]="loading()">{{ loading() ? 'Envoi…' : 'Envoyer la demande' }}</button>
      </form> }
      </section>
    </main>
  `,
      styles: [`:host{display:block;min-height:100vh;padding:clamp(16px,4vw,48px);background:#f5f4eb;color:#303b2c;font-family:'Segoe UI',system-ui,sans-serif}.public-page{width:min(1060px,100%);min-height:620px;margin:auto;display:grid;grid-template-columns:1fr .95fr;overflow:hidden;border:1px solid #fff;border-radius:22px;background:#fff;box-shadow:0 28px 80px #24312224}.public-visual{padding:34px;display:flex;flex-direction:column;justify-content:space-between;color:#fffdf5;background:linear-gradient(180deg,#1b2b2d55,#1b2b2dd6),url('/images/oliveconnect-hero.png') 86% center/cover}.public-visual-kicker,.public-visual-caption{font-size:10px;font-weight:800;letter-spacing:.12em;text-transform:uppercase}.public-visual h2{max-width:420px;margin:0 0 14px;color:#fffdf5;font-family:'Playfair Display',Georgia,serif;font-size:clamp(32px,4vw,48px);line-height:1.13}.public-visual p{max-width:350px;color:#eeecdf;font-size:13px;line-height:1.8}.public-card{align-self:center;padding:clamp(28px,4vw,50px);border:0;border-radius:0;box-shadow:none}.back-link{color:#62613b;font-size:12px;font-weight:700;text-decoration:none}.public-brand{margin:24px 0;display:flex;align-items:center;gap:11px;color:#283b2b;font-size:16px;font-weight:800;text-decoration:none}.public-brand small{display:block;margin-top:2px;color:#686b5b;font-size:9px;font-weight:600;letter-spacing:.06em;text-transform:uppercase}.public-brand-mark{width:40px;height:40px;display:block;object-fit:cover;border-radius:50%;background:#e8dfc3}.public-card h1{margin:0;color:#283b2b;font-family:'Playfair Display',Georgia,serif;font-size:32px;line-height:1.15}.public-card>p{color:#686b5b;font-size:12px;line-height:1.7}form{display:grid;gap:.9rem;margin-top:1.4rem}label{display:grid;gap:.4rem;color:#354235;font-size:12px;font-weight:700}input,textarea{width:100%;font:inherit;padding:.72rem .8rem;border:1px solid #dedfce;border-radius:9px;background:#fff}input:focus,textarea:focus{outline:3px solid #a5aa8b44;border-color:#74764f}button{min-height:44px;padding:.75rem 1rem;border:0;border-radius:9px;background:#283b2b;color:white;font:inherit;font-size:12px;font-weight:700;cursor:pointer}button:disabled{opacity:.6;cursor:not-allowed}@media(max-width:720px){:host{padding:12px}.public-page{max-width:540px;min-height:0;grid-template-columns:1fr;border-radius:16px}.public-visual{min-height:190px;padding:22px}.public-visual h2{margin-top:22px;font-size:30px}.public-visual p,.public-visual-caption{display:none}.public-card{padding:25px 21px}}`],
})
export class InscriptionPubliqueComponent {
  private readonly fb = inject(FormBuilder); private readonly service = inject(InscriptionService);
  readonly loading = signal(false); readonly error = signal<string | null>(null); readonly message = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    prenom: ['', [Validators.required, Validators.maxLength(100)]], nom: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]], telephone: ['', [Validators.maxLength(40)]],
    adresseVerger: ['', [Validators.required, Validators.maxLength(300)]],
  });
  submit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading.set(true); this.error.set(null);
    this.service.demander(this.form.getRawValue()).subscribe({
      next: () => { this.loading.set(false); this.message.set('Votre demande a été envoyée. Elle sera examinée par un administrateur.'); this.form.reset(); },
      error: e => { this.loading.set(false); this.error.set(e?.error?.message ?? 'Impossible d’envoyer la demande. Réessayez plus tard.'); },
    });
  }
}
