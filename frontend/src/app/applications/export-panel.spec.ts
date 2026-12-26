import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ExportPanel } from './export-panel';

describe('ExportPanel', () => {
  let fixture: ComponentFixture<ExportPanel>;
  let backend: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(ExportPanel);
    backend = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  afterEach(() => backend.verify());

  async function submit(from: string, to: string): Promise<void> {
    for (const [id, value] of [
      ['from', from],
      ['to', to],
    ]) {
      const field = page.querySelector<HTMLInputElement>('#' + id)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
    }
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  it("refuse une période inversée sans appeler l'API", async () => {
    await submit('2026-12-31', '2026-12-01');
    expect(page.textContent).toContain('La date de début doit précéder la date de fin.');
  });

  it("explique qu'il n'y a rien à exporter", async () => {
    await submit('2026-12-01', '2026-12-31');
    backend
      .expectOne('/api/applications/export?from=2026-12-01&to=2026-12-31')
      .flush(new Blob(), { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();
    expect(page.textContent).toContain('Aucune candidature envoyée entre ces deux dates.');
  });
});
