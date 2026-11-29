/** Base del API: en desarrollo la reenvía proxy.conf.json y en producción Nginx. */
export const API_URL = '/api';

export type EstadoLibro = 'DISPONIBLE' | 'NO_DISPONIBLE';

export interface Libro {
  id?: number;
  isbn: string;
  titulo: string;
  autor: string;
  ejemplaresDisponibles: number;
  estado?: EstadoLibro;
}

export interface Estudiante {
  id?: number;
  dni: string;
  nombre: string;
  estado?: 'ACTIVO' | 'INACTIVO';
}

export interface Prestamo {
  id: number;
  fechaPrestamo: string;
  estado: 'ACTIVO' | 'DEVUELTO';
  estudiante: Estudiante;
  libro: Libro;
}

/** Extrae {"mensaje": "..."} del backend; si no hay respuesta, un texto genérico. */
export function mensajeDeError(err: { status?: number; error?: { mensaje?: string } }): string {
  if (err?.error?.mensaje) {
    return err.error.mensaje;
  }
  return err?.status === 0 ? 'No se pudo conectar con el servidor' : 'Ocurrió un error inesperado';
}
