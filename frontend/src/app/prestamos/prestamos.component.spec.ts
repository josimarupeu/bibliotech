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
    libro: { id: 2, isbn: '978001', titulo: 'Programación Java', autor: 'Juan Pérez', ejemplaresDisponibles: 4, estado: 'DISPONIBLE' },
  };
  const devuelto: Prestamo = { ...prestamo, id: 4, estado: 'DEVUELTO' };

  function responderCarga(prestamos: Prestamo[] = [prestamo, devuelto]) {
    http.expectOne({ method: 'GET', url: '/api/estudiantes' }).flush([prestamo.estudiante]);
    http.expectOne({ method: 'GET', url: '/api/libros' }).flush([prestamo.libro]);
    http.expectOne({ method: 'GET', url: '/api/prestamos' }).flush(prestamos);
    fixture.detectChanges();
  }

  function click(selector: string) {
    (el.querySelector(selector) as HTMLButtonElement).click();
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
    responderCarga();
  });

  afterEach(() => http.verify());

  it('carga estudiantes, libros y préstamos y muestra los indicadores', () => {
    expect(el.querySelectorAll('[data-cy="fila-estudiante"]').length).toBe(1);
    expect(el.querySelectorAll('[data-cy="fila-libro-prestamo"]').length).toBe(1);
    expect(texto('stat-estudiantes')).toContain('1');
    expect(texto('stat-activos')).toContain('1');
    expect(texto('stat-devueltos')).toContain('1');
  });

  it('las listas desplegables ofrecen los estudiantes y libros cargados', () => {
    const opcionesEst = el.querySelectorAll('[data-cy="select-estudiante"] option');
    const opcionesLib = el.querySelectorAll('[data-cy="select-libro"] option');
    expect(opcionesEst.length).toBe(2); // "Seleccione…" + 1
    expect(opcionesEst[1].textContent).toContain('María Quispe');
    expect(opcionesLib[1].textContent).toContain('4 disp.');
  });

  it('por defecto muestra solo los préstamos activos y con "Todos" muestra también los devueltos', () => {
    expect(el.querySelectorAll('[data-cy="fila-prestamo"]').length).toBe(1);
    click('[data-cy="filtro-todos"]');
    expect(el.querySelectorAll('[data-cy="fila-prestamo"]').length).toBe(2);
    click('[data-cy="filtro-activos"]');
    expect(el.querySelectorAll('[data-cy="fila-prestamo"]').length).toBe(1);
  });

  it('muestra un aviso cuando no hay préstamos activos', () => {
    component.cargar();
    responderCarga([devuelto]);
    expect(texto('sin-prestamos')).toContain('No hay préstamos activos');
  });

  it('registra un estudiante válido (POST) y muestra que nace ACTIVO', () => {
    component.estudianteForm.setValue({ dni: '70123457', nombre: 'Luis Mamani' });
    click('[data-cy="btn-registrar-estudiante"]');
    const req = http.expectOne({ method: 'POST', url: '/api/estudiantes' });
    expect(req.request.body).toEqual({ dni: '70123457', nombre: 'Luis Mamani' });
    req.flush({ id: 2, dni: '70123457', nombre: 'Luis Mamani', estado: 'ACTIVO' });
    responderCarga();
    expect(texto('mensaje-estudiante')).toContain('ACTIVO');
  });

  it('DNI con menos de 8 dígitos: no envía el POST', () => {
    component.estudianteForm.setValue({ dni: '1234', nombre: 'Luis' });
    click('[data-cy="btn-registrar-estudiante"]');
    http.expectNone({ method: 'POST', url: '/api/estudiantes' });
    expect(texto('mensaje-estudiante')).toContain('8 dígitos');
  });

  it('muestra el 409 del backend por DNI duplicado', () => {
    component.estudianteForm.setValue({ dni: '70123456', nombre: 'María' });
    click('[data-cy="btn-registrar-estudiante"]');
    http.expectOne({ method: 'POST', url: '/api/estudiantes' })
      .flush({ mensaje: 'Ya existe un estudiante con el DNI 70123456' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    expect(texto('mensaje-estudiante')).toContain('Ya existe un estudiante');
  });

  it('RN-03 préstamo exitoso: envía POST con los ids elegidos y muestra los ejemplares restantes', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 2 });
    click('[data-cy="btn-prestar"]');
    const req = http.expectOne({ method: 'POST', url: '/api/prestamos' });
    expect(req.request.body).toEqual({ estudianteId: 1, libroId: 2 });
    req.flush(prestamo);
    responderCarga();
    expect(texto('mensaje-prestamo')).toContain('Préstamo #5 registrado');
    expect(texto('mensaje-prestamo')).toContain(': 4');
  });

  it('RN-03 sin ejemplares: muestra el mensaje 400 del backend como error', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 2 });
    click('[data-cy="btn-prestar"]');
    http.expectOne({ method: 'POST', url: '/api/prestamos' })
      .flush({ mensaje: 'El libro no tiene ejemplares disponibles' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();
    expect(texto('mensaje-prestamo')).toContain('no tiene ejemplares');
    expect(el.querySelector('[data-cy="mensaje-prestamo"]')?.classList).toContain('error');
  });

  it('RN-03 libro inexistente: muestra el mensaje 404', () => {
    component.prestamoForm.setValue({ estudianteId: 1, libroId: 99 });
    click('[data-cy="btn-prestar"]');
    http.expectOne({ method: 'POST', url: '/api/prestamos' })
      .flush({ mensaje: 'El libro no existe' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    expect(texto('mensaje-prestamo')).toContain('El libro no existe');
  });

  it('préstamo sin seleccionar estudiante ni libro: no envía el POST', () => {
    click('[data-cy="btn-prestar"]');
    http.expectNone({ method: 'POST', url: '/api/prestamos' });
    expect(texto('mensaje-prestamo')).toContain('Seleccione');
  });

  it('RN-04 el botón Devolver de la fila envía PUT y muestra la confirmación', () => {
    click('[data-cy="btn-devolver"]');
    const req = http.expectOne({ method: 'PUT', url: '/api/prestamos/5/devolucion' });
    req.flush({ ...prestamo, estado: 'DEVUELTO', libro: { ...prestamo.libro, ejemplaresDisponibles: 5 } });
    responderCarga([{ ...prestamo, estado: 'DEVUELTO' }]);
    expect(texto('mensaje-devolucion')).toContain('Préstamo #5 devuelto');
    expect(texto('mensaje-devolucion')).toContain('5');
  });

  it('solo los préstamos ACTIVOS tienen botón Devolver', () => {
    click('[data-cy="filtro-todos"]');
    expect(el.querySelectorAll('[data-cy="fila-prestamo"]').length).toBe(2);
    expect(el.querySelectorAll('[data-cy="btn-devolver"]').length).toBe(1);
  });

  it('RN-04 préstamo ya devuelto: muestra el mensaje 400', () => {
    component.devolver(prestamo);
    http.expectOne({ method: 'PUT', url: '/api/prestamos/5/devolucion' })
      .flush({ mensaje: 'El préstamo ya fue devuelto' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();
    expect(texto('mensaje-devolucion')).toContain('ya fue devuelto');
  });

  it('error sin mensaje del backend muestra un texto genérico', () => {
    component.devolver(prestamo);
    http.expectOne('/api/prestamos/5/devolucion').flush('fallo', { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(texto('mensaje-devolucion')).toContain('error inesperado');
  });
});
