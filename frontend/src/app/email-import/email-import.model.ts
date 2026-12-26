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
