import { ApplicationStatus, FieldChange, OfferSource } from '../applications/application.model';

export interface EmailChange {
  ref: number;
  company: string;
  position: string;
  location: string | null;
  source: OfferSource | null;
  status: ApplicationStatus;
  appliedOn: string | null;
  eventOn: string;
  notes: string | null;
}

export interface Candidate {
  id: number;
  position: string;
  status: ApplicationStatus;
  appliedOn: string | null;
  changes: FieldChange[];
}

export interface PreviewRow {
  change: EmailChange;
  action: 'CREATE' | 'UPDATE' | 'UP_TO_DATE' | 'CHOOSE';
  targetId: number | null;
  candidates: Candidate[];
}

/** applicationId vaut null pour créer une candidature. */
export interface Decision {
  change: EmailChange;
  applicationId: number | null;
}

export interface ApplyResult {
  created: number;
  updated: number;
  unchanged: number;
}

/** E-mail que l'application ne sait pas interpréter seule. */
export interface MailToRead {
  sender: string;
  subject: string;
  receivedOn: string;
  reason: string;
}

export interface ScanResult {
  rows: PreviewRow[];
  /** Objet de l'e-mail, par numéro de ligne (« ref »). */
  subjects: Record<number, string>;
  toRead: MailToRead[];
}
