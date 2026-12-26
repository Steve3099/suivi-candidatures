import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { JobApplication, Summary } from './application.model';
import { ApplicationsPage } from './applications-page';
import { todayIso } from './timeline';

const APPLICATION: JobApplication = {
  id: 7,
  company: 'Acme',
  position: 'Développeur Java',
  location: null,
  offerUrl: null,
  source: null,
  status: 'TO_SEND',
  appliedOn: null,
  followUpOn: null,
  followUpDue: false,
  notes: null,
};
const SUMMARY: Summary = {
  total: 1,
  followUpsDue: 0,
  byStatus: { TO_SEND: 1, SENT: 0, INTERVIEW: 0, OFFER: 0, REJECTED: 0 },
};

describe('ApplicationsPage', () => {
  let fixture: ComponentFixture<ApplicationsPage>;
  let backend: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(ApplicationsPage);
    fixture.componentRef.setInput('view', 'board');
    backend = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    await fixture.whenStable();
    await vi.waitFor(() => backend.expectOne('/api/applications').flush([APPLICATION]));
    backend.expectOne('/api/applications/summary').flush(SUMMARY);
    await fixture.whenStable();
  });

  function cards(status: string): number {
    return page.querySelectorAll(`[data-status='${status}'] li`).length;
  }

  async function moveTo(status: string): Promise<void> {
    const menu = page.querySelector<HTMLSelectElement>('li select')!;
    menu.value = status;
    menu.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  it('date du jour une candidature qui passe à « Envoyée »', async () => {
    await moveTo('SENT');
    expect(cards('SENT')).toBe(1);
    const request = backend.expectOne({ method: 'PUT', url: '/api/applications/7' }).request;
    expect(request.body).toMatchObject({ status: 'SENT', appliedOn: todayIso() });
  });

  it("remet la carte à sa place si l'API refuse", async () => {
    await moveTo('OFFER');
    expect(cards('OFFER')).toBe(1);
    backend
      .expectOne({ method: 'PUT', url: '/api/applications/7' })
      .flush(null, { status: 500, statusText: 'Error' });
    await fixture.whenStable();
    expect(cards('TO_SEND')).toBe(1);
    expect(page.querySelector('[role=alert]')).not.toBeNull();
  });
});
