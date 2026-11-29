import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PrestamoService } from './prestamo.service';

describe('PrestamoService', () => {
  let service: PrestamoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PrestamoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('listar hace GET /api/prestamos', () => {
    service.listar().subscribe();
    const req = http.expectOne('/api/prestamos');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('prestar hace POST /api/prestamos con {estudianteId, libroId}', () => {
    service.prestar(3, 9).subscribe();
    const req = http.expectOne('/api/prestamos');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ estudianteId: 3, libroId: 9 });
    req.flush({});
  });

  it('devolver hace PUT /api/prestamos/{id}/devolucion', () => {
    service.devolver(12).subscribe();
    const req = http.expectOne('/api/prestamos/12/devolucion');
    expect(req.request.method).toBe('PUT');
    req.flush({});
  });
});
