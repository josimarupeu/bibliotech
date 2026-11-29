import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Libro, mensajeDeError } from '../modelos';
import { LibroService } from './libro.service';

/** Validador: no admite texto compuesto solo de espacios. */
const noVacio = Validators.pattern(/.*\S.*/);

@Component({
  selector: 'app-libros',
  imports: [ReactiveFormsModule],
  templateUrl: './libros.component.html',
})
export class LibrosComponent implements OnInit {
  private readonly libroService = inject(LibroService);
  private readonly fb = inject(FormBuilder);

  readonly libros = signal<Libro[]>([]);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');
  readonly filtro = signal('');

  /** Lista filtrada por ISBN, título o autor (sin distinguir mayúsculas ni tildes). */
  readonly librosFiltrados = computed(() => {
    const q = normalizar(this.filtro());
    if (!q) {
      return this.libros();
    }
    return this.libros().filter((l) => normalizar(`${l.isbn} ${l.titulo} ${l.autor}`).includes(q));
  });

  readonly totalTitulos = computed(() => this.libros().length);
  readonly totalEjemplares = computed(() =>
    this.libros().reduce((suma, l) => suma + (l.ejemplaresDisponibles ?? 0), 0),
  );
  readonly agotados = computed(() => this.libros().filter((l) => l.estado === 'NO_DISPONIBLE').length);

  readonly form = this.fb.nonNullable.group({
    isbn: ['', [Validators.required, noVacio]],
    titulo: ['', [Validators.required, noVacio]],
    autor: ['', [Validators.required, noVacio]],
    ejemplaresDisponibles: [1, [Validators.required, Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.libroService.listar().subscribe({
      next: (libros) => this.libros.set(libros),
      error: (err) => this.mensajeError.set(mensajeDeError(err)),
    });
  }

  buscar(texto: string): void {
    this.filtro.set(texto);
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  registrar(): void {
    this.mensajeExito.set('');
    this.mensajeError.set('');
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return; // no se envía el POST
    }
    this.libroService.registrar(this.form.getRawValue()).subscribe({
      next: (libro) => {
        this.mensajeExito.set(`Libro "${libro.titulo}" registrado (${libro.estado})`);
        this.form.reset();
        this.cargar();
      },
      error: (err) => this.mensajeError.set(mensajeDeError(err)),
    });
  }
}

function normalizar(texto: string): string {
  return texto
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .trim();
}
