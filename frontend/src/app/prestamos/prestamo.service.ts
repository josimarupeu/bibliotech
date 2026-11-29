import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL, Prestamo } from '../modelos';

@Injectable({ providedIn: 'root' })
export class PrestamoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/prestamos`;

  listar(): Observable<Prestamo[]> {
    return this.http.get<Prestamo[]>(this.url);
  }

  prestar(estudianteId: number, libroId: number): Observable<Prestamo> {
    return this.http.post<Prestamo>(this.url, { estudianteId, libroId });
  }

  devolver(prestamoId: number): Observable<Prestamo> {
    return this.http.put<Prestamo>(`${this.url}/${prestamoId}/devolucion`, {});
  }
}
