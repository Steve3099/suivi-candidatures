import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  const navigateByUrl = vi.fn();

  beforeEach(() => {
    sessionStorage.setItem('session', JSON.stringify({ token: 'abc', email: 'a@example.com' }));
    navigateByUrl.mockReset();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: { navigateByUrl } },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    backend.verify();
    sessionStorage.clear();
  });

  it("ajoute le jeton aux appels de l'API", () => {
    http.get('/api/applications').subscribe();
    const request = backend.expectOne('/api/applications').request;
    expect(request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it("n'envoie pas le jeton à la connexion", () => {
    http.post('/api/auth/login', {}).subscribe();
    expect(backend.expectOne('/api/auth/login').request.headers.has('Authorization')).toBe(false);
  });

  it('déconnecte quand le jeton a expiré', () => {
    http.get('/api/applications').subscribe({ error: () => undefined });
    backend.expectOne('/api/applications').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(TestBed.inject(AuthService).token()).toBeNull();
    expect(navigateByUrl).toHaveBeenCalledWith('/connexion');
  });
});
