import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { LibroService } from '../libros/libro.service';
import { Estudiante, Libro, mensajeDeError } from '../modelos';
import { EstudianteService } from './estudiante.service';
import { PrestamoService } from './prestamo.service';

export interface Aviso {
  tipo: 'ok' | 'error';
  texto: string;
}

@Component({
  selector: 'app-prestamos',
  imports: [ReactiveFormsModule],
  templateUrl: './prestamos.component.html',
})
export class PrestamosComponent implements OnInit {
  private readonly estudianteService = inject(EstudianteService);
  private readonly prestamoService = inject(PrestamoService);
  private readonly libroService = inject(LibroService);
  private readonly fb = inject(FormBuilder);

  readonly estudiantes = signal<Estudiante[]>([]);
  readonly libros = signal<Libro[]>([]);
  readonly avisoEstudiante = signal<Aviso | null>(null);
  readonly avisoPrestamo = signal<Aviso | null>(null);
  readonly avisoDevolucion = signal<Aviso | null>(null);

  readonly estudianteForm = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    nombre: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
  });

  readonly prestamoForm = this.fb.group({
    estudianteId: [null as number | null, [Validators.required, Validators.min(1)]],
    libroId: [null as number | null, [Validators.required, Validators.min(1)]],
  });

  readonly devolucionForm = this.fb.group({
    prestamoId: [null as number | null, [Validators.required, Validators.min(1)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.estudianteService.listar().subscribe({ next: (e) => this.estudiantes.set(e), error: () => {} });
    this.libroService.listar().subscribe({ next: (l) => this.libros.set(l), error: () => {} });
  }

  registrarEstudiante(): void {
    if (this.estudianteForm.invalid) {
      this.estudianteForm.markAllAsTouched();
      this.avisoEstudiante.set({ tipo: 'error', texto: 'DNI de 8 dígitos y nombre son obligatorios' });
      return;
    }
    this.estudianteService.registrar(this.estudianteForm.getRawValue()).subscribe({
      next: (e) => {
        this.avisoEstudiante.set({ tipo: 'ok', texto: `Estudiante ${e.nombre} registrado con id ${e.id} (${e.estado})` });
        this.estudianteForm.reset();
        this.cargar();
      },
      error: (err) => this.avisoEstudiante.set({ tipo: 'error', texto: mensajeDeError(err) }),
    });
  }

  prestar(): void {
    if (this.prestamoForm.invalid) {
      this.prestamoForm.markAllAsTouched();
      this.avisoPrestamo.set({ tipo: 'error', texto: 'Indique el id del estudiante y el id del libro' });
      return;
    }
    const { estudianteId, libroId } = this.prestamoForm.getRawValue();
    this.prestamoService.prestar(estudianteId!, libroId!).subscribe({
      next: (p) => {
        this.avisoPrestamo.set({
          tipo: 'ok',
          texto: `Préstamo #${p.id} registrado. Ejemplares restantes de "${p.libro.titulo}": ${p.libro.ejemplaresDisponibles}`,
        });
        this.cargar();
      },
      error: (err) => this.avisoPrestamo.set({ tipo: 'error', texto: mensajeDeError(err) }),
    });
  }

  devolver(): void {
    if (this.devolucionForm.invalid) {
      this.devolucionForm.markAllAsTouched();
      this.avisoDevolucion.set({ tipo: 'error', texto: 'Indique el id del préstamo' });
      return;
    }
    const id = this.devolucionForm.getRawValue().prestamoId!;
    this.prestamoService.devolver(id).subscribe({
      next: (p) => {
        this.avisoDevolucion.set({
          tipo: 'ok',
          texto: `Préstamo #${p.id} devuelto. Ejemplares disponibles: ${p.libro.ejemplaresDisponibles}`,
        });
        this.cargar();
      },
      error: (err) => this.avisoDevolucion.set({ tipo: 'error', texto: mensajeDeError(err) }),
    });
  }
}
