import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { EmailImport } from './email-import';
import { EmailChange, PreviewRow } from './email-import.model';

const CHANGE: EmailChange = {
  ref: 1,
  company: 'Acme',
  position: 'Développeur Java',
  location: null,
  source: null,
  status: 'REJECTED',
  appliedOn: null,
  eventOn: '2026-12-20',
  notes: null,
};
const ROWS: PreviewRow[] = [
  { change: CHANGE, action: 'CREATE', targetId: null, candidates: [] },
  {
    change: { ...CHANGE, ref: 2 },
    action: 'CHOOSE',
    targetId: null,
    candidates: [
      {
        id: 7,
        position: 'Développeur Java',
        status: 'SENT',
        appliedOn: null,
        changes: [{ field: 'STATUS', oldValue: 'SENT', newValue: 'REJECTED' }],
      },
    ],
  },
];

describe('EmailImport', () => {
  let fixture: ComponentFixture<EmailImport>;
  let backend: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(EmailImport);
    backend = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    fixture.detectChanges();
    backend
      .expectOne('/api/mailbox/settings')
      .flush({ host: 'imap.example.com', port: 993, username: 'a@example.com' });
    await fixture.whenStable();
  });

  afterEach(() => backend.verify());

  async function choose(content: string): Promise<void> {
    const input = page.querySelector<HTMLInputElement>('input[type=file]')!;
    Object.defineProperty(input, 'files', { value: [new File([content], 'changements.json')] });
    input.dispatchEvent(new Event('change'));
    await new Promise((resolve) => setTimeout(resolve, 20));
    await fixture.whenStable();
  }

  it("refuse un fichier qui n'est pas du JSON", async () => {
    await choose('bonjour');
    expect(page.querySelector('[role=alert]')?.textContent).toContain('fichier de changements');
  });

  it("n'applique que les lignes cochées, avec la candidature choisie", async () => {
    await choose('{}');
    backend.expectOne('/api/email-import/preview').flush(ROWS);
    await fixture.whenStable();

    const confirm = page.querySelector<HTMLButtonElement>('.confirm button')!;
    expect(confirm.disabled).toBe(true);
    // Impossible de cocher une ligne douteuse avant d'avoir choisi la candidature.
    expect(page.querySelector<HTMLInputElement>('li input')!.disabled).toBe(true);

    const select = page.querySelector<HTMLSelectElement>('li select')!;
    select.value = '7';
    select.dispatchEvent(new Event('change'));
    await fixture.whenStable();
    confirm.click();

    const request = backend.expectOne('/api/email-import').request;
    expect(request.body).toEqual({ decisions: [{ change: ROWS[1].change, applicationId: 7 }] });
  });

  it('montre les changements trouvés dans la boîte et les e-mails à lire', async () => {
    page.querySelector<HTMLButtonElement>('.sources button')!.click();
    backend.expectOne('/api/mailbox/scan?days=30').flush({
      rows: ROWS,
      subjects: { 1: 'Votre candidature' },
      toRead: [
        {
          sender: 'Globex',
          subject: 'Échange',
          receivedOn: '2026-12-20',
          reason: 'Entretien possible',
        },
      ],
    });
    await fixture.whenStable();
    expect(page.textContent).toContain('Objet : Votre candidature');
    expect(page.textContent).toContain('Entretien possible');
    // Rien n'est coché d'avance.
    expect(page.querySelector<HTMLButtonElement>('.confirm button')!.disabled).toBe(true);
  });
});
