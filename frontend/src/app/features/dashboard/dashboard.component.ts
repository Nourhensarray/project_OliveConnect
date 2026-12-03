import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';

import { DashboardData, PerformanceDashboardData } from '../../core/models/auth.models';
import { AuthService } from '../../core/services/auth.service';
import { DashboardService } from '../../core/services/dashboard.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, FormsModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit {
  private readonly dashboardService = inject(DashboardService);
  readonly authService = inject(AuthService);

  readonly loading = signal(true);
  readonly perfLoading = signal(false);
  readonly recalculating = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly perfErrorMessage = signal<string | null>(null);
  readonly perfMessage = signal<string | null>(null);

  readonly data = signal<DashboardData | null>(null);
  readonly performances = signal<PerformanceDashboardData | null>(null);

  readonly dateDebut = signal('');
  readonly dateFin = signal('');

  readonly roleDistributionEntries = computed(() => {
    const rep = this.data()?.repartitionParRole;
    if (!rep) {
      return [];
    }
    return Object.entries(rep).map(([label, count]) => ({ label, count }));
  });

  readonly maxQuantiteRecoltee = computed(() => {
    const list = this.performances()?.rendementsParVerger ?? [];
    return Math.max(1, ...list.map((r) => r.quantiteRecolteeKg));
  });

  ngOnInit(): void {
    forkJoin({
      dashboard: this.dashboardService.getDashboard(),
      performances: this.dashboardService.getPerformances().pipe(
        catchError((err) => {
          this.perfErrorMessage.set(
            err?.error?.message ?? 'Impossible de charger les indicateurs de performance.',
          );
          return of(null);
        }),
      ),
    }).subscribe({
      next: ({ dashboard, performances }) => {
        this.data.set(dashboard);
        this.performances.set(performances);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(
          err?.error?.message ?? 'Accès au tableau de bord non autorisé.',
        );
      },
    });
  }

  refreshPerformances(): void {
    this.perfLoading.set(true);
    this.perfMessage.set(null);
    this.dashboardService
      .getPerformances(this.dateDebut() || undefined, this.dateFin() || undefined)
      .subscribe({
        next: (perf) => {
          this.performances.set(perf);
          this.perfLoading.set(false);
        },
        error: () => {
          this.perfLoading.set(false);
        },
      });
  }

  resetDates(): void {
    this.dateDebut.set('');
    this.dateFin.set('');
    this.refreshPerformances();
  }

  recalculerSnapshot(): void {
    this.recalculating.set(true);
    this.perfMessage.set(null);
    this.dashboardService
      .recalculerIndicateurs(this.dateDebut() || undefined, this.dateFin() || undefined)
      .subscribe({
        next: (res) => {
          this.recalculating.set(false);
          this.perfMessage.set(
            `${res.indicateursEnregistres} indicateur(s) agrégé(s) enregistré(s) dans la collection indicateurs.`,
          );
          this.refreshPerformances();
        },
        error: (err) => {
          this.recalculating.set(false);
          this.errorMessage.set(
            err?.error?.message ?? 'Erreur lors du recalcul des indicateurs.',
          );
        },
      });
  }

  barWidthPct(value: number, max: number): number {
    if (max <= 0) {
      return 0;
    }
    return Math.min(100, Math.max(4, Math.round((value / max) * 100)));
  }

  formatDelai(hours: number): string {
    if (hours === 0) {
      return '0 h (à l’heure)';
    }
    const sign = hours > 0 ? '+' : '';
    return `${sign}${hours} h`;
  }
}
