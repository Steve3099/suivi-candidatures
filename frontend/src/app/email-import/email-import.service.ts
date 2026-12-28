import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApplyResult, Decision, PreviewRow, ScanResult } from './email-import.model';

const URL = '/api/email-import';

@Injectable({ providedIn: 'root' })
export class EmailImportService {
  private readonly http = inject(HttpClient);

  /** Le contenu du fichier est vérifié par l'API ; cet appel n'écrit rien. */
  preview(file: unknown): Observable<PreviewRow[]> {
    return this.http.post<PreviewRow[]>(`${URL}/preview`, file);
  }

  /** Lit la boîte mail configurée dans les paramètres ; cet appel n'écrit rien non plus. */
  scan(days: number): Observable<ScanResult> {
    return this.http.post<ScanResult>('/api/mailbox/scan', null, { params: { days } });
  }

  apply(decisions: Decision[]): Observable<ApplyResult> {
    return this.http.post<ApplyResult>(URL, { decisions });
  }
}
