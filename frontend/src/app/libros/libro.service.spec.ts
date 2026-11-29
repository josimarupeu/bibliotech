import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Libro } from '../modelos';
import { LibroService } from './libro.service';

describe('LibroService', () => {
  let service: LibroService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LibroService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('listar hace GET /api/libros', () => {
    // Arrange
    const libros: Libro[] = [{ id: 1, isbn: '978001', titulo: 'Programación Java', autor: 'Juan Pérez', ejemplaresDisponibles: 5, estado: 'DISPONIBLE' }];
    let resultado: Libro[] = [];
    // Act
    service.listar().subscribe((r) => (resultado = r));
    const req = http.expectOne('/api/libros');
    req.flush(libros);
    // Assert
    expect(req.request.method).toBe('GET');
    expect(resultado).toEqual(libros);
  });

  it('buscar hace GET /api/libros/{id}', () => {
    service.buscar(7).subscribe();
    const req = http.expectOne('/api/libros/7');
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('registrar hace POST /api/libros con el libro en el cuerpo', () => {
    // Arrange
    const nuevo: Libro = { isbn: '978001', titulo: 'Programación Java', autor: 'Juan Pérez', ejemplaresDisponibles: 5 };
    // Act
    service.registrar(nuevo).subscribe();
    const req = http.expectOne('/api/libros');
    // Assert
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(nuevo);
    req.flush({ ...nuevo, id: 1 });
  });
});
