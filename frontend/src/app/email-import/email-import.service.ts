import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApplyResult, Decision, PreviewRow } from './email-import.model';

const URL = '/api/email-import';

@Injectable({ providedIn: 'root' })
export class EmailImportService {
  private readonly http = inject(HttpClient);

  /** Le contenu du fichier est vérifié par l'API ; cet appel n'écrit rien. */
  preview(file: unknown): Observable<PreviewRow[]> {
    return this.http.post<PreviewRow[]>(`${URL}/preview`, file);
  }

  apply(decisions: Decision[]): Observable<ApplyResult> {
    return this.http.post<ApplyResult>(URL, { decisions });
  }
}
