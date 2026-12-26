import { JobApplication } from './application.model';
import { TODAY_POSITION, ticks, track } from './timeline';

describe('timeline', () => {
  const today = new Date(2026, 11, 26, 23, 30);
  const application: JobApplication = {
    id: 1,
    company: 'Acme',
    position: 'Développeur Java',
    location: null,
    offerUrl: null,
    source: null,
    status: 'SENT',
    appliedOn: '2026-12-26',
    followUpOn: null,
    followUpDue: false,
    notes: null,
  };

  it("place aujourd'hui aux trois quarts de la frise", () => {
    expect(TODAY_POSITION).toBe(75);
    expect(track(application, today).sentAt).toBe(75);
    expect(ticks(today).map((tick) => tick.date)).toEqual([
      '2026-11-14',
      '2026-11-28',
      '2026-12-12',
    ]);
  });

  it('ramène les dates trop anciennes ou trop lointaines aux bords', () => {
    const result = track(
      { ...application, appliedOn: '2026-01-05', followUpOn: '2027-03-01' },
      today,
    );
    expect(result).toEqual({ sentAt: 0, sentBefore: true, waiting: true, followUpAt: 100 });
  });

  it("n'affiche ni attente ni relance après une réponse", () => {
    const result = track({ ...application, status: 'REJECTED', followUpOn: '2026-12-28' }, today);
    expect(result.waiting).toBe(false);
    expect(result.followUpAt).toBeNull();
  });

  it("n'affiche rien pour une candidature à envoyer", () => {
    expect(track({ ...application, status: 'TO_SEND' }, today).sentAt).toBeNull();
  });
});
