import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { EMPTY, catchError, debounceTime, forkJoin, switchMap } from 'rxjs';
import { errorMessage } from '../api-error';
import { ApplicationBoard } from './application-board';
import { ApplicationList } from './application-list';
import {
  ApplicationStatus,
  Filters,
  JobApplication,
  STATUSES,
  StatusChange,
  Summary,
} from './application.model';
import { ApplicationService } from './application.service';
import { ExportPanel } from './export-panel';
import { todayIso } from './timeline';

const NO_FILTER: Filters = { q: '', status: '', followUpDue: false };

/** Charge les candidatures et les montre en tableau ou en liste, selon la route. */
@Component({
  imports: [ApplicationBoard, ApplicationList, ExportPanel, RouterLink],
  selector: 'app-applications-page',
  templateUrl: './applications-page.html',
  styleUrl: './applications-page.css',
})
export class ApplicationsPage {
  private readonly service = inject(ApplicationService);

  /** Fourni par la route. */
  readonly view = input.required<'board' | 'list'>();

  protected readonly statuses = STATUSES;
  protected readonly filters = signal<Filters>(NO_FILTER);
  protected readonly applications = signal<JobApplication[] | null>(null);
  protected readonly summary = signal<Summary | null>(null);
  protected readonly error = signal('');
  protected readonly exporting = signal(false);
  protected readonly hasFilter = computed(() => {
    const { q, status, followUpDue } = this.filters();
    return q.trim() !== '' || status !== '' || followUpDue;
  });

  constructor() {
    toObservable(this.filters)
      .pipe(
        debounceTime(200),
        // switchMap annule la recherche précédente si un filtre change entre-temps.
        switchMap((filters) =>
          forkJoin([this.service.search(filters), this.service.summary()]).pipe(
            catchError((error: unknown) => {
              this.error.set(errorMessage(error));
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(([applications, summary]) => {
        this.applications.set(applications);
        this.summary.set(summary);
      });
  }

  protected search(q: string): void {
    this.updateFilters({ q });
  }

  protected toggleFollowUpDue(): void {
    this.updateFilters({ followUpDue: !this.filters().followUpDue });
  }

  protected showStatus(value: string): void {
    this.updateFilters({ status: value as ApplicationStatus | '' });
  }

  protected clearFilters(): void {
    this.filters.set(NO_FILTER);
  }

  /** Affiche le nouveau statut tout de suite, puis revient en arrière si l'API refuse. */
  protected changeStatus({ application, status }: StatusChange): void {
    if (status === application.status) {
      return;
    }
    // Une candidature qui passe à « Envoyée » sans date a été envoyée aujourd'hui.
    const appliedOn = application.appliedOn ?? (status === 'SENT' ? todayIso() : null);
    const updated: JobApplication = { ...application, status, appliedOn };

    this.error.set('');
    this.replace(updated);
    this.service.update(application.id, updated).subscribe({
      next: () => this.updateFilters({}),
      error: (error: unknown) => {
        this.replace(application);
        this.error.set(errorMessage(error));
      },
    });
  }

  private replace(updated: JobApplication): void {
    this.applications.update(
      (applications) =>
        applications?.map((item) => (item.id === updated.id ? updated : item)) ?? null,
    );
  }

  /** Une nouvelle référence d'objet suffit à relancer la recherche, même sans changement. */
  private updateFilters(change: Partial<Filters>): void {
    this.filters.update((filters) => ({ ...filters, ...change }));
  }
}
