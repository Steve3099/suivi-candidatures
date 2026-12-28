import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { ThemeService } from './theme.service';

describe('App', () => {
  afterEach(() => {
    sessionStorage.clear();
    localStorage.clear();
  });

  async function render(): Promise<string> {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return fixture.nativeElement.textContent;
  }

  it("n'affiche pas le menu avant la connexion", async () => {
    sessionStorage.clear();
    expect(await render()).not.toContain('Se déconnecter');
  });

  it('affiche les vues et la déconnexion une fois connecté', async () => {
    sessionStorage.setItem('session', JSON.stringify({ token: 'abc', email: 'a@example.com' }));
    const text = await render();
    expect(text).toContain('Tableau');
    expect(text).toContain('Liste');
    expect(text).toContain('Se déconnecter');
  });

  it('garde le mode nuit choisi', async () => {
    document.documentElement.dataset['theme'] = 'light';
    sessionStorage.setItem('session', JSON.stringify({ token: 'abc', email: 'a@example.com' }));
    expect(await render()).toContain('Mode nuit');

    TestBed.inject(ThemeService).toggle();
    expect(document.documentElement.dataset['theme']).toBe('dark');
    expect(localStorage.getItem('theme')).toBe('dark');
  });
});
