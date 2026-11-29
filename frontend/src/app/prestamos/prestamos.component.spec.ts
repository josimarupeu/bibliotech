import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Prestamo } from '../modelos';
import { PrestamosComponent } from './prestamos.component';

describe('PrestamosComponent', () => {
  let fixture: ComponentFixture<PrestamosComponent>;
  let component: PrestamosComponent;
  let http: HttpTestingController;
  let el: HTMLElement;

  const prestamo: Prestamo = {
    id: 5,
    fechaPrestamo: '2026-11-29',
    estado: 'ACTIVO',
    estudiante: { id: 1, dni: '70123456', nombre: 'María Quispe', estado: 'ACTIVO' },
    libro: { id: 2, isbn: '978001', titulo: 'Programación Java', autor: 'Juan Pérez', ejemplaresDisponibles: 4 },
  };

  function responderCargaInicial() {
    http.expectOne({ method: 'GET', url: '/api/estudiantes' }).flush([{ id: 1, dni: '70123456', nombre: 'María Quispe', estado: 'ACTIVO' }]);
    http.expectOne({ method: 'GET', url: '/api/libros' }).flush([prestamo.libro]);
  }

  function click(dataCy: string) {
    (el.querySelector(`[data-cy="${dataCy}"]`) as HTMLButtonElement).click();
    fixture.detectChanges();
  }

  function texto(dataCy: string): string {
    return el.querySelector(`[data-cy="${dataCy}"]`)?.textContent ?? '';
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PrestamosComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(PrestamosComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges();
    responderCargaInicial();
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('carga y muestra estudiantes y libros', () => {
    expect(el.querySelectorAll('[data-cy="fila-estudiante"]').length).toBe(1);
    expect(el.querySelectorAll('[data-cy="fila-libro-prestamo"]').length).toBe(1);
  });

  it('registra un estudiante válido (POST) y muestra que nace ACTIVO', () => {
    component.estudianteForm.setValue({ dni: '70123457', nombre: 'Luis Mamani' });
    click('btn-registrar-estudiante');
    const req = http.expectOne({ method: 'POST', url: '/api/estudiantes' });
    expect(req.request.body).toEqual({ dni: '70123457', nombre: 'Luis Mamani' });
    req.flush({ id: 2, dni: '70123457', nombre: 'Luis Mamani', estado: 'ACTIVO' });
    responderCargaInicial();
    fixture.detectChanges();
    expect(texto('mensaje-estudiante')).toContain('ACTIVO');
  });

  it('DNI con menos de 8 dígitos: no envía el POST', () => {
    component.estudianteForm.setValue({ dni: '1234', nombre: 'Luis' });
    click('btn-registrar-estudiante');
    http.expectNone({ method: 'POST', url: '/api/estudiantes' });
    expect(texto('mensaje-estudiante')).toContain('8 dígitos');
  });

  it('muestra el 409 del backend por DNI duplicado', () => {
    component.estudianteForm.setValue({ dni: '70123456', nombre: 'María' });
    click('btn-registrar-estudiante');
    http.expectOne({ method: 'POST', url: '/api/estudiantes' })
      .flush({ mensaje: 'Ya existe un estudiante con el DNI 70123456' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    expect(texto('mensaje-estudiante')).toContain('Ya existe un estudiante');
  });

  it('RN-03 préstamo exitoso: envía POST y muestra los ejemplares restantes', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 2 });
    click('btn-prestar');
    const req = http.expectOne({ method: 'POST', url: '/api/prestamos' });
    expect(req.request.body).toEqual({ estudianteId: 1, libroId: 2 });
    req.flush(prestamo);
    responderCargaInicial();
    fixture.detectChanges();
    expect(texto('mensaje-prestamo')).toContain('Préstamo #5 registrado');
    expect(texto('mensaje-prestamo')).toContain(': 4');
  });

  it('RN-03 sin ejemplares: muestra el mensaje 400 del backend', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 2 });
    click('btn-prestar');
    http.expectOne({ method: 'POST', url: '/api/prestamos' })
      .flush({ mensaje: 'El libro no tiene ejemplares disponibles' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();
    expect(texto('mensaje-prestamo')).toContain('no tiene ejemplares');
    expect(el.querySelector('[data-cy="mensaje-prestamo"]')?.classList).toContain('error');
  });

  it('RN-03 libro inexistente: muestra el mensaje 404', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 99 });
    click('btn-prestar');
    http.expectOne({ method: 'POST', url: '/api/prestamos' })
      .flush({ mensaje: 'El libro no existe' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    expect(texto('mensaje-prestamo')).toContain('El libro no existe');
  });

  it('préstamo sin ids: no envía el POST', () => {
    click('btn-prestar');
    http.expectNone({ method: 'POST', url: '/api/prestamos' });
    expect(texto('mensaje-prestamo')).toContain('Indique');
  });

  it('RN-04 devolución exitosa: envía PUT y muestra DEVUELTO', () => {
    component.devolucionForm.setValue({ prestamoId: 5 });
    click('btn-devolver');
    const req = http.expectOne({ method: 'PUT', url: '/api/prestamos/5/devolucion' });
    req.flush({ ...prestamo, estado: 'DEVUELTO', libro: { ...prestamo.libro, ejemplaresDisponibles: 5 } });
    responderCargaInicial();
    fixture.detectChanges();
    expect(texto('mensaje-devolucion')).toContain('Préstamo #5 devuelto');
    expect(texto('mensaje-devolucion')).toContain('5');
  });

  it('RN-04 préstamo ya devuelto: muestra el mensaje 400', () => {
    component.devolucionForm.setValue({ prestamoId: 5 });
    click('btn-devolver');
    http.expectOne({ method: 'PUT', url: '/api/prestamos/5/devolucion' })
      .flush({ mensaje: 'El préstamo ya fue devuelto' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();
    expect(texto('mensaje-devolucion')).toContain('ya fue devuelto');
  });

  it('devolución sin id: no envía el PUT', () => {
    click('btn-devolver');
    http.expectNone({ method: 'PUT', url: '/api/prestamos/5/devolucion' });
    expect(texto('mensaje-devolucion')).toContain('Indique');
  });

  it('error sin respuesta del backend muestra un mensaje genérico', () => {
    component.devolucionForm.setValue({ prestamoId: 5 });
    click('btn-devolver');
    http.expectOne('/api/prestamos/5/devolucion').flush('fallo', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(texto('mensaje-devolucion')).toContain('error inesperado');
  });
});
