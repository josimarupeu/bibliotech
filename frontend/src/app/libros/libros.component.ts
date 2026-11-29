import { Component, OnInit, inject, signal } from '@angular/core';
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
