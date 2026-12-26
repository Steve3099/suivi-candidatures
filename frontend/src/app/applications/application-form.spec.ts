import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ApplicationForm } from './application-form';

describe('ApplicationForm', () => {
  let fixture: ComponentFixture<ApplicationForm>;
  let backend: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    fixture = TestBed.createComponent(ApplicationForm);
    backend = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  afterEach(() => backend.verify());

  function type(id: string, value: string): void {
    const field = page.querySelector<HTMLInputElement>('#' + id)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  async function submit(): Promise<void> {
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  it("signale les champs obligatoires sans appeler l'API", async () => {
    await submit();
    expect(page.textContent).toContain("Indiquez le nom de l'entreprise.");
    expect(page.textContent).toContain("Indiquez l'intitulé du poste.");
  });

  it('envoie les champs facultatifs vides comme absents', async () => {
    type('company', 'Acme');
    type('position', 'Développeur Java');
    await submit();
    const request = backend.expectOne({ method: 'POST', url: '/api/applications' });
    expect(request.request.body).toEqual({
      company: 'Acme',
      position: 'Développeur Java',
      location: null,
      offerUrl: null,
      source: null,
      status: 'TO_SEND',
      appliedOn: null,
      followUpOn: null,
      notes: null,
    });
    request.flush({});
  });
});
