import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Filters,
  HistoryEntry,
  JobApplication,
  JobApplicationInput,
  Summary,
} from './application.model';

const URL = '/api/applications';

@Injectable({ providedIn: 'root' })
export class ApplicationService {
  private readonly http = inject(HttpClient);

  search(filters: Filters): Observable<JobApplication[]> {
    let params = new HttpParams();
    if (filters.q.trim()) {
      params = params.set('q', filters.q.trim());
    }
    if (filters.status) {
      params = params.set('status', filters.status);
    }
    if (filters.followUpDue) {
      params = params.set('followUpDue', true);
    }
    return this.http.get<JobApplication[]>(URL, { params });
  }

  summary(): Observable<Summary> {
    return this.http.get<Summary>(`${URL}/summary`);
  }

  /** Télécharge le classeur Excel ; un simple lien n'enverrait pas le jeton. */
  export(from: string, to: string): Observable<Blob> {
    return this.http.get(`${URL}/export`, { params: { from, to }, responseType: 'blob' });
  }

  get(id: number): Observable<JobApplication> {
    return this.http.get<JobApplication>(`${URL}/${id}`);
  }

  history(id: number): Observable<HistoryEntry[]> {
    return this.http.get<HistoryEntry[]>(`${URL}/${id}/history`);
  }

  create(input: JobApplicationInput): Observable<JobApplication> {
    return this.http.post<JobApplication>(URL, input);
  }

  update(id: number, input: JobApplicationInput): Observable<JobApplication> {
    return this.http.put<JobApplication>(`${URL}/${id}`, input);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${URL}/${id}`);
  }
}
