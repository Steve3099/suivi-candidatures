import { formatDate } from '@angular/common';
import { ChangedField, FieldChange, OfferSource, STATUSES, sourceLabel } from './application.model';

const FIELD_LABELS: Record<ChangedField, string> = {
  CREATION: 'Candidature ajoutée',
  STATUS: 'Statut',
  APPLIED_ON: "Date d'envoi",
  FOLLOW_UP_ON: 'Date de relance',
  COMPANY: 'Entreprise',
  POSITION: 'Poste',
  LOCATION: 'Lieu',
  SOURCE: 'Origine',
  OFFER_URL: "Lien de l'offre",
  NOTES: 'Notes',
};

/** Décrit un changement en une phrase, par exemple « Statut : « Envoyée » devient « Entretien » ». */
export function describeChange({ field, oldValue, newValue }: FieldChange, locale: string): string {
  const label = FIELD_LABELS[field];
  const before = format(field, oldValue, locale);
  const after = format(field, newValue, locale);
  if (field === 'CREATION') {
    return after ? `${label} avec le statut ${quote(after)}` : label;
  }
  if (field === 'NOTES') {
    return 'Notes modifiées';
  }
  if (before === null) {
    return `${label} : ${quote(after)}`;
  }
  return after === null
    ? `${label} : ${quote(before)} supprimé`
    : `${label} : ${quote(before)} devient ${quote(after)}`;
}

function format(field: ChangedField, value: string | null, locale: string): string | null {
  if (value === null) {
    return null;
  }
  switch (field) {
    case 'CREATION':
    case 'STATUS':
      return STATUSES.find((status) => status.value === value)?.label ?? value;
    case 'SOURCE':
      return sourceLabel(value as OfferSource) ?? value;
    case 'APPLIED_ON':
    case 'FOLLOW_UP_ON':
      return formatDate(value, 'd MMM y', locale);
    default:
      return value;
  }
}

/** Espaces insécables : le guillemet ne part jamais seul à la ligne. */
function quote(value: string | null): string {
  return `«\u00a0${value}\u00a0»`;
}
