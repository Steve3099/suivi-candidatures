export type ApplicationStatus = 'TO_SEND' | 'SENT' | 'INTERVIEW' | 'OFFER' | 'REJECTED';

export const STATUSES: readonly { value: ApplicationStatus; label: string }[] = [
  { value: 'TO_SEND', label: 'À envoyer' },
  { value: 'SENT', label: 'Envoyée' },
  { value: 'INTERVIEW', label: 'Entretien' },
  { value: 'OFFER', label: 'Offre reçue' },
  { value: 'REJECTED', label: 'Refusée' },
];

export type OfferSource =
  | 'LINKEDIN'
  | 'INDEED'
  | 'WTTJ'
  | 'HELLOWORK'
  | 'APEC'
  | 'FRANCE_TRAVAIL'
  | 'COMPANY_SITE'
  | 'REFERRAL'
  | 'OTHER';

export const SOURCES: readonly { value: OfferSource; label: string }[] = [
  { value: 'LINKEDIN', label: 'LinkedIn' },
  { value: 'INDEED', label: 'Indeed' },
  { value: 'WTTJ', label: 'Welcome to the Jungle' },
  { value: 'HELLOWORK', label: 'HelloWork' },
  { value: 'APEC', label: 'Apec' },
  { value: 'FRANCE_TRAVAIL', label: 'France Travail' },
  { value: 'COMPANY_SITE', label: "Site de l'entreprise" },
  { value: 'REFERRAL', label: 'Réseau ou recommandation' },
  { value: 'OTHER', label: 'Autre' },
];

export function sourceLabel(source: OfferSource | null): string | null {
  return SOURCES.find(({ value }) => value === source)?.label ?? null;
}

export interface JobApplicationInput {
  company: string;
  position: string;
  location: string | null;
  offerUrl: string | null;
  source: OfferSource | null;
  status: ApplicationStatus;
  appliedOn: string | null;
  followUpOn: string | null;
  notes: string | null;
}

export interface JobApplication extends JobApplicationInput {
  id: number;
  followUpDue: boolean;
}

export interface Summary {
  total: number;
  followUpsDue: number;
  byStatus: Record<ApplicationStatus, number>;
}

export interface Filters {
  q: string;
  status: ApplicationStatus | '';
  followUpDue: boolean;
}

export interface StatusChange {
  application: JobApplication;
  status: ApplicationStatus;
}

export type ChangedField =
  | 'CREATION'
  | 'STATUS'
  | 'APPLIED_ON'
  | 'FOLLOW_UP_ON'
  | 'COMPANY'
  | 'POSITION'
  | 'LOCATION'
  | 'SOURCE'
  | 'OFFER_URL'
  | 'NOTES';

export interface FieldChange {
  field: ChangedField;
  oldValue: string | null;
  newValue: string | null;
}

export interface HistoryEntry {
  changedAt: string;
  origin: 'MANUAL' | 'EMAIL';
  changes: FieldChange[];
}
