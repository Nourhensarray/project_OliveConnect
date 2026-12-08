import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { apiUrlInterceptor } from './api-url.interceptor';
import { authInterceptor } from './auth.interceptor';
import { environment } from '../../../environments/environment';

describe('apiUrlInterceptor & authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let originalApiUrl: string;

  beforeEach(() => {
    originalApiUrl = environment.apiUrl;
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiUrlInterceptor, authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    environment.apiUrl = originalApiUrl;
    httpMock.verify();
    localStorage.clear();
  });

  it('préfixe /api/* avec l’URL Render de production sans doubler /api ni utiliser localhost', () => {
    environment.apiUrl = 'https://project-oliveconnect-backend.onrender.com/';

    http.post('/api/auth/login', { email: 'a@b.tn', password: 'secret' }).subscribe();

    const req = httpMock.expectOne('https://project-oliveconnect-backend.onrender.com/api/auth/login');
    expect(req.request.url).not.toContain('localhost');
    expect(req.request.url).not.toContain('8081');
    expect(req.request.url).not.toContain('/api/api');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('transmet le jeton Bearer après authentification sans altérer une URL déjà absolue', () => {
    environment.apiUrl = 'https://project-oliveconnect-backend.onrender.com';
    localStorage.setItem('oliveconnect_token', 'jwt-prod-token');

    http.get('https://project-oliveconnect-backend.onrender.com/api/auth/me').subscribe();

    const req = httpMock.expectOne('https://project-oliveconnect-backend.onrender.com/api/auth/me');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-prod-token');
    req.flush({});
  });

  it('garde /api sur la même origine Nginx et transmet le jeton Bearer', () => {
    environment.apiUrl = '';
    localStorage.setItem('oliveconnect_token', 'jwt-nginx-token');

    http.get('/api/auth/me').subscribe();

    const req = httpMock.expectOne('/api/auth/me');
    expect(req.request.url).toBe('/api/auth/me');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-nginx-token');
    req.flush({});
  });
});
