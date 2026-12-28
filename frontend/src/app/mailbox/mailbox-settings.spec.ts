import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MailboxSettings } from './mailbox-settings';

const URL = '/api/mailbox/settings';

describe('MailboxSettings', () => {
  let fixture: ComponentFixture<MailboxSettings>;
  let backend: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(MailboxSettings);
    backend = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    fixture.detectChanges();
  });

  afterEach(() => backend.verify());

  function fill(id: string, value: string): void {
    const input = page.querySelector<HTMLInputElement>(`#${id}`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  it('propose Gmail et vide le mot de passe après la connexion', async () => {
    backend.expectOne(URL).flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();
    fill('username', 'a@example.com');
    fill('password', 'secret');
    page.querySelector<HTMLButtonElement>('button[type=submit]')!.click();

    const { request, flush } = open('PUT');
    expect(request.body).toEqual({
      username: 'a@example.com',
      password: 'secret',
      host: 'imap.gmail.com',
      port: 993,
    });
    flush({ username: 'a@example.com', host: 'imap.gmail.com', port: 993 });
    await fixture.whenStable();
    expect(page.querySelector('[role=status]')?.textContent).toContain('Connexion réussie');
    expect(page.querySelector<HTMLInputElement>('#password')!.value).toBe('');
  });

  it('affiche le refus de la boîte mail', async () => {
    backend
      .expectOne(URL)
      .flush({ username: 'a@example.com', host: 'imap.example.com', port: 993 });
    await fixture.whenStable();
    expect(page.querySelector<HTMLInputElement>('#host')!.value).toBe('imap.example.com');
    page.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    open('PUT').flush(
      { detail: 'La boîte mail refuse la connexion.' },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await fixture.whenStable();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('refuse la connexion');
  });

  function open(method: string) {
    const test = backend.expectOne({ method, url: URL });
    return { request: test.request, flush: test.flush.bind(test) };
  }
});
