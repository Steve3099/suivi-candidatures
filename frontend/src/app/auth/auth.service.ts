import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface Session {
  token: string;
  email: string;
}

const STORAGE_KEY = 'session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  // sessionStorage : la session disparaît quand l'onglet est fermé.
  private readonly session = signal<Session | null>(readSession());

  readonly token = computed(() => this.session()?.token ?? null);
  readonly email = computed(() => this.session()?.email ?? null);

  login(email: string, password: string): Observable<Session> {
    return this.open('/api/auth/login', email, password);
  }

  register(email: string, password: string): Observable<Session> {
    return this.open('/api/auth/register', email, password);
  }

  logout(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
    this.router.navigateByUrl('/connexion');
  }

  private open(url: string, email: string, password: string): Observable<Session> {
    return this.http.post<Session>(url, { email, password }).pipe(
      tap((session) => {
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
        this.session.set(session);
      }),
    );
  }
}

function readSession(): Session | null {
  try {
    return JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null') as Session | null;
  } catch {
    return null;
  }
}
