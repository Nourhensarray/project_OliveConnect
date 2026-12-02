import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  AlerteCreateRequest,
  AlerteResponse,
  TypeAlerte,
} from '../../../core/models/alerte.model';
import { VergerResponse } from '../../../core/models/verger.model';
import { AlerteService } from '../../../core/services/alerte.service';
import { VergerService } from '../../../core/services/verger.service';

@Component({
  selector: 'app-mes-alertes',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './mes-alertes.component.html',
  styleUrl: './mes-alertes.component.scss',
})
export class MesAlertesComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly alerteService = inject(AlerteService);
  private readonly vergerService = inject(VergerService);

  readonly vergers = signal<VergerResponse[]>([]);
  readonly alertes = signal<AlerteResponse[]>([]);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly types: { value: TypeAlerte; label: string }[] = [
    { value: 'RAVAGEURS', label: 'Ravageurs / Maladie' },
    { value: 'PLUIE', label: 'Pluie / Intemperies' },
    { value: 'MATURITE', label: 'Maturite avancee' },
    { value: 'AUTRE', label: 'Autre probleme' },
  ];

  readonly form = this.fb.nonNullable.group({
    vergerId: ['', Validators.required],
    type: ['RAVAGEURS' as TypeAlerte, Validators.required],
    longitude: [10.76, [Validators.required, Validators.min(-180), Validators.max(180)]],
    latitude: [34.74, [Validators.required, Validators.min(-90), Validators.max(90)]],
    photoUrl: [''],
    description: ['', [Validators.maxLength(1000)]],
    urgente: [false],
  });

  ngOnInit(): void {
    this.chargerDonnees();
  }

  chargerDonnees(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.vergerService.listerMesVergers(true).subscribe({
      next: (list) => {
        this.vergers.set(list);
        if (list.length === 1 && !this.form.controls.vergerId.value) {
          this.onVergerChange(list[0].id);
        }
      },
      error: () => {},
    });

    this.alerteService.listerMesAlertes().subscribe({
      next: (list) => {
        this.alertes.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.message || 'Impossible de charger vos alertes.');
      },
    });
  }

  onVergerChange(vergerId: string): void {
    this.form.controls.vergerId.setValue(vergerId);
    const v = this.vergers().find((x) => x.id === vergerId);
    if (v?.localisation) {
      this.form.patchValue({
        longitude: v.localisation.longitude,
        latitude: v.localisation.latitude,
      });
    }
  }

  utiliserPositionGps(): void {
    if (!navigator.geolocation) {
      this.errorMessage.set('La geolocalisation nest pas supportee par ce navigateur.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.form.patchValue({
          longitude: Number(pos.coords.longitude.toFixed(6)),
          latitude: Number(pos.coords.latitude.toFixed(6)),
        });
      },
      () => this.errorMessage.set('Impossible de recuperer votre position GPS.')
    );
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Veuillez choisir un verger et verifier les coordonnees.');
      return;
    }

    const raw = this.form.getRawValue();
    const payload: AlerteCreateRequest = {
      vergerId: raw.vergerId,
      type: raw.type,
      position: {
        longitude: Number(raw.longitude),
        latitude: Number(raw.latitude),
      },
      photoUrl: raw.photoUrl.trim() || undefined,
      description: raw.description.trim() || undefined,
      urgente: raw.urgente,
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.alerteService.signalerAlerte(payload).subscribe({
      next: (created) => {
        this.submitting.set(false);
        this.alertes.update((prev) => [created, ...prev]);
        this.successMessage.set(`Alerte ${created.type} signalee au responsable de collecte.`);
        this.form.patchValue({ photoUrl: '', description: '', urgente: false });
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(err?.error?.message || "Erreur lors de l'envoi de l'alerte.");
      },
    });
  }
}
