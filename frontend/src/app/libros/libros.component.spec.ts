import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Libro } from '../modelos';
import { LibrosComponent } from './libros.component';

describe('LibrosComponent', () => {
  let fixture: ComponentFixture<LibrosComponent>;
  let component: LibrosComponent;
  let http: HttpTestingController;
  let el: HTMLElement;

  const libros: Libro[] = [
    { id: 1, isbn: '978001', titulo: 'Programación Java', autor: 'Juan Pérez', ejemplaresDisponibles: 5, estado: 'DISPONIBLE' },
    { id: 2, isbn: '978002', titulo: 'Pruebas de Software', autor: 'Ana Ruiz', ejemplaresDisponibles: 0, estado: 'NO_DISPONIBLE' },
  ];

  function llenar(isbn: string, titulo: string, autor: string, ejemplares: number) {
    component.form.setValue({ isbn, titulo, autor, ejemplaresDisponibles: ejemplares });
  }

  function enviar() {
    (el.querySelector('[data-cy="btn-registrar-libro"]') as HTMLButtonElement).click();
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LibrosComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(LibrosComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges(); // ngOnInit → GET /api/libros
  });

  afterEach(() => http.verify());

  it('lista los libros con isbn, título, autor, ejemplares y estado', () => {
    // Act
    http.expectOne({ method: 'GET', url: '/api/libros' }).flush(libros);
    fixture.detectChanges();
    // Assert
    const filas = el.querySelectorAll('[data-cy="fila-libro"]');
    expect(filas.length).toBe(2);
    expect(filas[0].querySelector('[data-cy="libro-isbn"]')?.textContent).toContain('978001');
    expect(filas[0].querySelector('[data-cy="libro-autor"]')?.textContent).toContain('Juan Pérez');
    expect(filas[1].querySelector('[data-cy="libro-estado"]')?.textContent).toContain('NO_DISPONIBLE');
  });

  it('muestra los indicadores: títulos, ejemplares y agotados', () => {
    http.expectOne('/api/libros').flush(libros);
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="stat-titulos"]')?.textContent).toContain('2');
    expect(el.querySelector('[data-cy="stat-ejemplares"]')?.textContent).toContain('5');
    expect(el.querySelector('[data-cy="stat-agotados"]')?.textContent).toContain('1');
  });

  it('el buscador filtra por título o autor sin importar mayúsculas ni tildes', () => {
    http.expectOne('/api/libros').flush(libros);
    fixture.detectChanges();
    const buscador = el.querySelector('[data-cy="buscar-libro"]') as HTMLInputElement;
    buscador.value = 'PROGRAMACION';
    buscador.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(el.querySelectorAll('[data-cy="fila-libro"]').length).toBe(1);
    buscador.value = 'nada que coincida';
    buscador.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="sin-libros"]')?.textContent).toContain('Ningún libro coincide');
  });

  it('muestra un aviso cuando no hay libros', () => {
    http.expectOne('/api/libros').flush([]);
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="sin-libros"]')).toBeTruthy();
  });

  it('ISBN obligatorio: con ISBN vacío no envía el POST y muestra el error', () => {
    // Arrange
    http.expectOne('/api/libros').flush([]);
    llenar('', 'Programación Java', 'Juan Pérez', 5);
    // Act
    enviar();
    // Assert
    http.expectNone({ method: 'POST', url: '/api/libros' });
    expect(component.form.controls.isbn.hasError('required')).toBeTrue();
    expect(el.querySelector('[data-cy="error-isbn"]')).toBeTruthy();
  });

  it('título y autor obligatorios (solo espacios no vale): no envía el POST', () => {
    http.expectOne('/api/libros').flush([]);
    llenar('978001', '   ', '', 5);
    enviar();
    http.expectNone({ method: 'POST', url: '/api/libros' });
    expect(el.querySelector('[data-cy="error-titulo"]')).toBeTruthy();
    expect(el.querySelector('[data-cy="error-autor"]')).toBeTruthy();
  });

  it('ejemplares negativos: el formulario es inválido y no envía el POST', () => {
    http.expectOne('/api/libros').flush([]);
    llenar('978001', 'Programación Java', 'Juan Pérez', -1);
    enviar();
    http.expectNone({ method: 'POST', url: '/api/libros' });
    expect(component.form.controls.ejemplaresDisponibles.hasError('min')).toBeTrue();
    expect(el.querySelector('[data-cy="error-ejemplares"]')).toBeTruthy();
  });

  it('borde: 0 ejemplares es válido, envía el POST y recarga la lista', () => {
    // Arrange
    http.expectOne('/api/libros').flush([]);
    llenar('978003', 'Borde', 'Autor', 0);
    // Act
    enviar();
    const post = http.expectOne({ method: 'POST', url: '/api/libros' });
    expect(post.request.body).toEqual({ isbn: '978003', titulo: 'Borde', autor: 'Autor', ejemplaresDisponibles: 0 });
    post.flush({ id: 3, isbn: '978003', titulo: 'Borde', autor: 'Autor', ejemplaresDisponibles: 0, estado: 'NO_DISPONIBLE' });
    http.expectOne({ method: 'GET', url: '/api/libros' }).flush([]);
    fixture.detectChanges();
    // Assert
    expect(el.querySelector('[data-cy="mensaje-exito"]')?.textContent).toContain('NO_DISPONIBLE');
  });

  it('muestra el mensaje del backend ante un 409 (ISBN duplicado)', () => {
    http.expectOne('/api/libros').flush([]);
    llenar('978001', 'Programación Java', 'Juan Pérez', 5);
    enviar();
    http.expectOne({ method: 'POST', url: '/api/libros' })
      .flush({ mensaje: 'Ya existe un libro con el ISBN 978001' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="mensaje-error"]')?.textContent).toContain('Ya existe un libro con el ISBN 978001');
  });

  it('muestra el mensaje del backend ante un 400', () => {
    http.expectOne('/api/libros').flush([]);
    llenar('978001', 'Programación Java', 'Juan Pérez', 5);
    enviar();
    http.expectOne({ method: 'POST', url: '/api/libros' })
      .flush({ mensaje: 'El ISBN es obligatorio' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="mensaje-error"]')?.textContent).toContain('El ISBN es obligatorio');
  });

  it('muestra error de conexión si el backend no responde al listar', () => {
    http.expectOne('/api/libros').error(new ProgressEvent('error'), { status: 0 });
    fixture.detectChanges();
    expect(el.querySelector('[data-cy="mensaje-error"]')?.textContent).toContain('No se pudo conectar');
  });
});
