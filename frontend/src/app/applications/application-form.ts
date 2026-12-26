import { Component, OnInit, inject, input, numberAttribute, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../api-error';
import {
  ApplicationStatus,
  JobApplicationInput,
  OfferSource,
  SOURCES,
  STATUSES,
} from './application.model';
import { ApplicationHistory } from './application-history';
import { ApplicationService } from './application.service';

@Component({
  imports: [ApplicationHistory, ReactiveFormsModule, RouterLink],
  selector: 'app-application-form',
  templateUrl: './application-form.html',
  styleUrl: './application-form.css',
})
export class ApplicationForm implements OnInit {
  private readonly service = inject(ApplicationService);
  private readonly router = inject(Router);

  /** Fourni par la route « candidatures/:id » ; absent pour une nouvelle candidature. */
  readonly id = input(undefined, {
    transform: (value: string | undefined) =>
      value === undefined ? undefined : numberAttribute(value),
  });

  /** Colonne du tableau d'où vient la création : « candidatures/nouvelle?statut=SENT ». */
  readonly statut = input<string>();

  protected readonly statuses = STATUSES;
  protected readonly sources = SOURCES;
  protected readonly form = inject(NonNullableFormBuilder).group({
    company: ['', [Validators.required, Validators.maxLength(150), Validators.pattern(/\S/)]],
    position: ['', [Validators.required, Validators.maxLength(150), Validators.pattern(/\S/)]],
    location: ['', Validators.maxLength(150)],
    offerUrl: ['', [Validators.maxLength(1000), Validators.pattern(/^\s*https?:\/\/\S+\s*$/i)]],
    source: ['' as OfferSource | ''],
    status: ['TO_SEND' as ApplicationStatus],
    appliedOn: [''],
    followUpOn: [''],
    notes: ['', Validators.maxLength(4000)],
  });
  protected readonly loading = signal(false);
  protected readonly pending = signal(false);
  protected readonly confirmingDelete = signal(false);
  protected readonly error = signal('');

  ngOnInit(): void {
    const id = this.id();
    if (id === undefined) {
      const status = STATUSES.find(({ value }) => value === this.statut());
      if (status) {
        this.form.controls.status.setValue(status.value);
      }
      return;
    }
    this.loading.set(true);
    this.service.get(id).subscribe({
      next: (application) => {
        this.form.setValue({
          company: application.company,
          position: application.position,
          location: application.location ?? '',
          offerUrl: application.offerUrl ?? '',
          source: application.source ?? '',
          status: application.status,
          appliedOn: application.appliedOn ?? '',
          followUpOn: application.followUpOn ?? '',
          notes: application.notes ?? '',
        });
        this.loading.set(false);
      },
      error: (error: unknown) => this.error.set(errorMessage(error)),
    });
  }

  protected save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.pending()) {
      return;
    }
    const value = this.form.getRawValue();
    const body: JobApplicationInput = {
      ...value,
      location: value.location || null,
      offerUrl: value.offerUrl || null,
      source: value.source || null,
      appliedOn: value.appliedOn || null,
      followUpOn: value.followUpOn || null,
      notes: value.notes || null,
    };
    const id = this.id();
    this.pending.set(true);
    (id === undefined ? this.service.create(body) : this.service.update(id, body)).subscribe({
      next: () => this.backToList(),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected delete(): void {
    const id = this.id();
    if (id === undefined || this.pending()) {
      return;
    }
    this.pending.set(true);
    this.service.delete(id).subscribe({
      next: () => this.backToList(),
      error: (error: unknown) => this.fail(error),
    });
  }

  private backToList(): void {
    this.router.navigateByUrl('/candidatures');
  }

  private fail(error: unknown): void {
    this.error.set(errorMessage(error));
    this.pending.set(false);
  }
}
