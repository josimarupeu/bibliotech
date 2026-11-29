import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EstudianteService } from './estudiante.service';

describe('EstudianteService', () => {
  let service: EstudianteService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EstudianteService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('listar hace GET /api/estudiantes', () => {
    service.listar().subscribe();
    const req = http.expectOne('/api/estudiantes');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('registrar hace POST /api/estudiantes con dni y nombre', () => {
    service.registrar({ dni: '70123456', nombre: 'María Quispe' }).subscribe();
    const req = http.expectOne('/api/estudiantes');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ dni: '70123456', nombre: 'María Quispe' });
    req.flush({ id: 1, dni: '70123456', nombre: 'María Quispe', estado: 'ACTIVO' });
  });
});
