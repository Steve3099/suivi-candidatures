import { JobApplication } from './application.model';

/** La frise montre les 6 dernières semaines et les 2 prochaines. */
const DAYS_BEFORE = 42;
const DAYS_AFTER = 14;
const DAY = 24 * 60 * 60 * 1000;

export interface TimelineTick {
  position: number;
  date: string;
}

export interface TimelineTrack {
  /** Position de l'envoi, en % de la largeur ; null si la candidature n'est pas envoyée. */
  sentAt: number | null;
  /** L'envoi est antérieur au début de la frise. */
  sentBefore: boolean;
  /** Trait entre l'envoi et aujourd'hui, tant qu'une réponse est attendue. */
  waiting: boolean;
  /** Position de la relance ; null si elle n'est pas prévue ou plus utile. */
  followUpAt: number | null;
}

export const TODAY_POSITION = (DAYS_BEFORE / (DAYS_BEFORE + DAYS_AFTER)) * 100;

export function ticks(today: Date): TimelineTick[] {
  return [42, 28, 14].map((daysAgo) => ({
    position: ((DAYS_BEFORE - daysAgo) / (DAYS_BEFORE + DAYS_AFTER)) * 100,
    date: new Date(toDay(today) - daysAgo * DAY).toISOString().slice(0, 10),
  }));
}

export function track(application: JobApplication, today: Date): TimelineTrack {
  const waiting = application.status === 'SENT' || application.status === 'INTERVIEW';
  const sent = application.status === 'TO_SEND' ? null : application.appliedOn;
  return {
    sentAt: sent ? position(sent, today) : null,
    sentBefore: sent !== null && daysFromToday(sent, today) < -DAYS_BEFORE,
    waiting,
    followUpAt: waiting && application.followUpOn ? position(application.followUpOn, today) : null,
  };
}

/** Une date hors de la frise est ramenée au bord le plus proche. */
function position(date: string, today: Date): number {
  const day = Math.min(DAYS_AFTER, Math.max(-DAYS_BEFORE, daysFromToday(date, today)));
  return ((day + DAYS_BEFORE) / (DAYS_BEFORE + DAYS_AFTER)) * 100;
}

function daysFromToday(date: string, today: Date): number {
  return Math.round((Date.parse(date) - toDay(today)) / DAY);
}

/** Jour du calendrier local, exprimé en UTC pour ignorer les changements d'heure. */
function toDay(date: Date): number {
  return Date.UTC(date.getFullYear(), date.getMonth(), date.getDate());
}

/** Date locale du jour, au format AAAA-MM-JJ. */
export function todayIso(): string {
  return new Date(toDay(new Date())).toISOString().slice(0, 10);
}
