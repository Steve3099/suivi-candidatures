import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

const URL = '/api/mailbox/settings';

/** L'API ne renvoie jamais le mot de passe. */
export interface MailboxAccount {
  host: string;
  port: number;
  username: string;
}

@Injectable({ providedIn: 'root' })
export class MailboxService {
  private readonly http = inject(HttpClient);

  /** Null si aucune boîte n'est configurée. */
  settings(): Observable<MailboxAccount | null> {
    return this.http.get<MailboxAccount | null>(URL);
  }

  /** L'API vérifie la connexion avant d'enregistrer. Mot de passe vide : garder l'actuel. */
  save(account: MailboxAccount & { password: string }): Observable<MailboxAccount> {
    return this.http.put<MailboxAccount>(URL, account);
  }

  delete(): Observable<void> {
    return this.http.delete<void>(URL);
  }
}
