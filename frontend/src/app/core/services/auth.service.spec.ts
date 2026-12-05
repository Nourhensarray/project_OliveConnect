import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { AuthService } from './auth.service';
import { AuthResponse } from '../models/auth.models';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('stores token, user and droits on login and checks role/droits helpers', () => {
    const mockResponse: AuthResponse = {
      token: 'jwt-token-123',
      type: 'Bearer',
      user: {
        id: 'u1',
        nom: 'Trabelsi',
        prenom: 'Karim',
        email: 'karim@oliveconnect.tn',
        role: 'AGRICULTEUR',
        roleLibelle: 'Agriculteur',
        actif: true,
      },
      droits: ['CONSULTER_SES_VERGERS'],
    };

    service.login({ email: 'karim@oliveconnect.tn', password: 'Olive123!' }).subscribe();

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush(mockResponse);

    expect(service.isAuthenticated()).toBe(true);
    expect(service.isAdmin()).toBe(false);
    expect(service.hasRole(['AGRICULTEUR'])).toBe(true);
    expect(service.hasDroit('CONSULTER_TABLEAU_BORD')).toBe(false);
    expect(service.hasDroit('CREER_COMPTE')).toBe(false);
    expect(service.getDefaultRoute()).toBe('/vergers');
  });

  it('clears session on logout', () => {
    localStorage.setItem('oliveconnect_token', 'abc');
    service.logout(false);
    expect(service.isAuthenticated()).toBe(false);
    expect(service.getToken()).toBeNull();
  });

  it('dirige le responsable du pressoir vers son tableau de bord', () => {
    service.login({ email: 'rp@oliveconnect.tn', password: 'Olive123!' }).subscribe();
    httpMock.expectOne('/api/auth/login').flush({
      token: 'jwt-rp',
      type: 'Bearer',
      user: {
        id: 'rp1',
        nom: 'Pressoir',
        prenom: 'Responsable',
        email: 'rp@oliveconnect.tn',
        role: 'RESPONSABLE_PRESSOIR',
        roleLibelle: 'Responsable du pressoir',
        actif: true,
      },
      droits: ['CONSULTER_TABLEAU_BORD', 'GERER_PRESSOIR'],
    });

    expect(service.getDefaultRoute()).toBe('/dashboard');
  });

  it('met à jour les informations personnelles sans perdre le jeton', () => {
    service.login({ email: 'karim@oliveconnect.tn', password: 'Olive123!' }).subscribe();
    httpMock.expectOne('/api/auth/login').flush({
      token: 'jwt-token', type: 'Bearer',
      user: { id: 'u1', nom: 'Trabelsi', prenom: 'Karim', email: 'karim@oliveconnect.tn', role: 'AGRICULTEUR', roleLibelle: 'Agriculteur', actif: true },
      droits: ['CONSULTER_SES_VERGERS'],
    });
    service.updateProfile({ nom: 'Nouveau', prenom: 'Karim', email: 'karim@oliveconnect.tn', telephone: '+216 22 000 000' }).subscribe();
    const req = httpMock.expectOne('/api/auth/profile');
    expect(req.request.method).toBe('POST');
    req.flush({ id: 'u1', nom: 'Nouveau', prenom: 'Karim', email: 'karim@oliveconnect.tn', telephone: '+216 22 000 000', role: 'AGRICULTEUR', roleLibelle: 'Agriculteur', actif: true });
    expect(service.getToken()).toBe('jwt-token');
    expect(service.currentUser()?.nom).toBe('Nouveau');
  });
});
