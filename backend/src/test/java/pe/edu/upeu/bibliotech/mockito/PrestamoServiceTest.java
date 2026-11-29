package pe.edu.upeu.bibliotech.mockito;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upeu.bibliotech.exception.RecursoNoEncontradoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.*;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.repository.PrestamoRepository;
import pe.edu.upeu.bibliotech.service.PrestamoService;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrestamoServiceTest {

    @Mock
    private PrestamoRepository prestamoRepository;
    @Mock
    private LibroRepository libroRepository;
    @Mock
    private EstudianteRepository estudianteRepository;

    @InjectMocks
    private PrestamoService prestamoService;

    private Libro libro(int ejemplares) {
        Libro l = new Libro("978001", "Programación Java", "Juan Pérez", ejemplares);
        l.setId(10L);
        return l;
    }

    private Estudiante estudiante() {
        Estudiante e = new Estudiante("70123456", "María Quispe");
        e.setId(1L);
        return e;
    }

    @Test
    @DisplayName("Préstamo exitoso: guarda el libro con un ejemplar menos y el préstamo ACTIVO")
    void registrarPrestamo_exitoso_guardaPrestamoYLibro() {
        // Arrange
        Libro libro = libro(2);
        Estudiante estudiante = estudiante();
        when(libroRepository.findById(10L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findByIdAndEstado(1L, EstadoEstudiante.ACTIVO)).thenReturn(Optional.of(estudiante));
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, EstadoPrestamo.ACTIVO)).thenReturn(0L);
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo resultado = prestamoService.registrarPrestamo(1L, 10L);
        // Assert
        ArgumentCaptor<Prestamo> captor = ArgumentCaptor.forClass(Prestamo.class);
        verify(prestamoRepository).save(captor.capture());
        verify(libroRepository).save(libro);
        assertEquals(EstadoPrestamo.ACTIVO, captor.getValue().getEstado());
        assertSame(estudiante, captor.getValue().getEstudiante());
        assertEquals(1, libro.getEjemplaresDisponibles());
        assertSame(captor.getValue(), resultado);
    }

    @Test
    @DisplayName("Rechazo: libro inexistente no guarda nada")
    void registrarPrestamo_libroInexistente_noGuarda() {
        // Arrange
        when(libroRepository.findById(10L)).thenReturn(Optional.empty());
        // Act
        assertThrows(RecursoNoEncontradoException.class, () -> prestamoService.registrarPrestamo(1L, 10L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
        verifyNoInteractions(estudianteRepository);
    }

    @Test
    @DisplayName("Rechazo: libro sin ejemplares no guarda nada")
    void registrarPrestamo_sinEjemplares_noGuarda() {
        // Arrange
        when(libroRepository.findById(10L)).thenReturn(Optional.of(libro(0)));
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 10L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechazo: estudiante INACTIVO no guarda nada")
    void registrarPrestamo_estudianteInactivo_noGuarda() {
        // Arrange
        when(libroRepository.findById(10L)).thenReturn(Optional.of(libro(3)));
        when(estudianteRepository.findByIdAndEstado(1L, EstadoEstudiante.ACTIVO)).thenReturn(Optional.empty());
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 10L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(prestamoRepository, never()).countByEstudianteIdAndEstado(any(), any());
    }

    @Test
    @DisplayName("Rechazo: 3 préstamos activos no guarda nada")
    void registrarPrestamo_tresActivos_noGuarda() {
        // Arrange
        when(libroRepository.findById(10L)).thenReturn(Optional.of(libro(3)));
        when(estudianteRepository.findByIdAndEstado(1L, EstadoEstudiante.ACTIVO)).thenReturn(Optional.of(estudiante()));
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, EstadoPrestamo.ACTIVO)).thenReturn(3L);
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 10L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devolución exitosa: guarda libro y préstamo DEVUELTO")
    void devolverLibro_exitoso_guarda() {
        // Arrange
        Libro libro = libro(0);
        Prestamo prestamo = new Prestamo(estudiante(), libro, LocalDate.now(), EstadoPrestamo.ACTIVO);
        when(prestamoRepository.findById(7L)).thenReturn(Optional.of(prestamo));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);
        // Act
        Prestamo resultado = prestamoService.devolverLibro(7L);
        // Assert
        verify(libroRepository).save(libro);
        verify(prestamoRepository).save(prestamo);
        assertEquals(EstadoPrestamo.DEVUELTO, resultado.getEstado());
        assertEquals(1, libro.getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("Rechazo: devolver un préstamo ya devuelto no guarda nada")
    void devolverLibro_yaDevuelto_noGuarda() {
        // Arrange
        Prestamo prestamo = new Prestamo(estudiante(), libro(1), LocalDate.now(), EstadoPrestamo.DEVUELTO);
        when(prestamoRepository.findById(7L)).thenReturn(Optional.of(prestamo));
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.devolverLibro(7L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Listar pide los préstamos ordenados por id descendente")
    void listar_ordenaPorIdDescendente() {
        // Arrange
        when(prestamoRepository.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "id"))).thenReturn(java.util.List.of());
        // Act
        prestamoService.listar();
        // Assert
        verify(prestamoRepository).findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "id"));
    }

    @Test
    @DisplayName("Rechazo: devolver un préstamo inexistente no guarda nada")
    void devolverLibro_inexistente_noGuarda() {
        // Arrange
        when(prestamoRepository.findById(7L)).thenReturn(Optional.empty());
        // Act
        assertThrows(RecursoNoEncontradoException.class, () -> prestamoService.devolverLibro(7L));
        // Assert
        verify(prestamoRepository, never()).save(any());
    }
}
