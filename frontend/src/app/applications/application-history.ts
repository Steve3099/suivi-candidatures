import { DatePipe } from '@angular/common';
import { Component, LOCALE_ID, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap } from 'rxjs';
import { FieldChange } from './application.model';
import { ApplicationService } from './application.service';
import { describeChange } from './change-text';

/** Ce qui est arrivé à une candidature, du plus récent au plus ancien. */
@Component({
  imports: [DatePipe],
  selector: 'app-application-history',
  templateUrl: './application-history.html',
  styleUrl: './application-history.css',
})
export class ApplicationHistory {
  private readonly service = inject(ApplicationService);
  private readonly locale = inject(LOCALE_ID);

  readonly applicationId = input.required<number>();

  /** undefined pendant le chargement, null en cas d'erreur. */
  protected readonly entries = toSignal(
    toObservable(this.applicationId).pipe(
      switchMap((id) => this.service.history(id).pipe(catchError(() => of(null)))),
    ),
  );

  protected describe(change: FieldChange): string {
    return describeChange(change, this.locale);
  }
}
