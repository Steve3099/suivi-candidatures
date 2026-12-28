import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../app.routes';

describe('Vue en liste', () => {
  afterEach(() => sessionStorage.clear());

  it('ouvre la fiche de la candidature', async () => {
    sessionStorage.setItem('session', JSON.stringify({ token: 'abc', email: 'a@example.com' }));
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    const harness = await RouterTestingHarness.create('/candidatures/liste');
    const backend = TestBed.inject(HttpTestingController);
    await vi.waitFor(() =>
      backend
        .expectOne('/api/applications')
        .flush([{ id: 7, company: 'Acme', position: 'Développeur', status: 'TO_SEND' }]),
    );
    backend.expectOne('/api/applications/summary').flush({
      total: 1,
      followUpsDue: 0,
      byStatus: { TO_SEND: 1, SENT: 0, INTERVIEW: 0, OFFER: 0, REJECTED: 0 },
    });
    await vi.waitFor(() => {
      const link = harness.routeNativeElement!.querySelector('a.company');
      expect(link?.getAttribute('href')).toBe('/candidatures/7');
    });
  });
});
