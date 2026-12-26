import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ApplicationHistory } from './application-history';
import { FieldChange, HistoryEntry } from './application.model';

registerLocaleData(localeFr);

describe('ApplicationHistory', () => {
  async function render(changes: FieldChange[], origin: HistoryEntry['origin']): Promise<string> {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'fr' },
      ],
    });
    const fixture = TestBed.createComponent(ApplicationHistory);
    fixture.componentRef.setInput('applicationId', 7);
    await fixture.whenStable();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/applications/7/history')
      .flush([{ changedAt: '2026-12-26T12:00:00Z', origin, changes }]);
    await fixture.whenStable();
    return fixture.nativeElement.textContent.replaceAll('\u00a0', ' ');
  }

  it('décrit les changements en français', async () => {
    const text = await render(
      [
        { field: 'STATUS', oldValue: 'TO_SEND', newValue: 'SENT' },
        { field: 'APPLIED_ON', oldValue: null, newValue: '2026-12-26' },
        { field: 'LOCATION', oldValue: 'Nice', newValue: null },
        { field: 'NOTES', oldValue: null, newValue: null },
      ],
      'MANUAL',
    );
    expect(text).toContain('Statut : « À envoyer » devient « Envoyée »');
    expect(text).toContain("Date d'envoi : « 26 déc. 2026 »");
    expect(text).toContain('Lieu : « Nice » supprimé');
    expect(text).toContain('Notes modifiées');
    expect(text).not.toContain('e-mail');
  });

  it("indique qu'un changement vient d'un e-mail", async () => {
    const text = await render(
      [{ field: 'STATUS', oldValue: 'SENT', newValue: 'INTERVIEW' }],
      'EMAIL',
    );
    expect(text).toContain('depuis un e-mail');
  });
});
