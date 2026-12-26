import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { errorMessage } from '../api-error';
import { ApplicationService } from './application.service';
import { todayIso } from './timeline';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-export-panel',
  templateUrl: './export-panel.html',
  styleUrl: './export-panel.css',
})
export class ExportPanel {
  private readonly service = inject(ApplicationService);

  readonly closed = output<void>();

  /** Par défaut : du premier jour du mois à aujourd'hui. */
  protected readonly form = inject(NonNullableFormBuilder).group({
    from: [todayIso().slice(0, 8) + '01', Validators.required],
    to: [todayIso(), Validators.required],
  });
  protected readonly error = signal('');
  protected readonly pending = signal(false);

  protected export(): void {
    const { from, to } = this.form.getRawValue();
    if (this.pending()) {
      return;
    }
    if (this.form.invalid) {
      this.error.set('Indiquez les deux dates.');
      return;
    }
    if (from > to) {
      this.error.set('La date de début doit précéder la date de fin.');
      return;
    }
    this.error.set('');
    this.pending.set(true);
    this.service.export(from, to).subscribe({
      next: (file) => {
        download(file, `candidatures_${from}_${to}.xlsx`);
        this.closed.emit();
      },
      error: (error: unknown) => {
        const empty = error instanceof HttpErrorResponse && error.status === 404;
        this.error.set(
          empty ? 'Aucune candidature envoyée entre ces deux dates.' : errorMessage(error),
        );
        this.pending.set(false);
      },
    });
  }
}

function download(file: Blob, name: string): void {
  const url = URL.createObjectURL(file);
  const link = document.createElement('a');
  link.href = url;
  link.download = name;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url));
}
