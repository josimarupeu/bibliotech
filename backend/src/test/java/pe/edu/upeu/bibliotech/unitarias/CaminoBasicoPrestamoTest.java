package pe.edu.upeu.bibliotech.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Método del camino básico (ver docs/camino-basico.md).
 * registrarPrestamo: V(G) = 5 caminos independientes.
 * devolverLibro:     V(G) = 3 caminos independientes.
 */
@ExtendWith(MockitoExtension.class)
class CaminoBasicoPrestamoTest {

    private static final Long ESTUDIANTE_ID = 1L;
    private static final Long LIBRO_ID = 10L;

    @Mock
    private PrestamoRepository prestamoRepository;
    @Mock
    private LibroRepository libroRepository;
    @Mock
    private EstudianteRepository estudianteRepository;

    private PrestamoService servicio;
    private Estudiante estudiante;

    @BeforeEach
    void preparar() {
        servicio = new PrestamoService(prestamoRepository, libroRepository, estudianteRepository);
        estudiante = new Estudiante("70123456", "María Quispe");
        estudiante.setId(ESTUDIANTE_ID);
    }

    private Libro libroCon(int ejemplares) {
        Libro libro = new Libro("978001", "Programación Java", "Juan Pérez", ejemplares);
        libro.setId(LIBRO_ID);
        return libro;
    }

    // ---------------- registrarPrestamo ----------------

    @Test
    @DisplayName("C1 registrarPrestamo: 1-2-3-15 libro no existe")
    void c1_libroNoExiste() {
        // Arrange
        when(libroRepository.findById(LIBRO_ID)).thenReturn(Optional.empty());
        // Act
        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.registrarPrestamo(ESTUDIANTE_ID, LIBRO_ID));
        // Assert
        assertEquals("El libro no existe", ex.getMessage());
    }

    @Test
    @DisplayName("C2 registrarPrestamo: 1-2-4-5-6-15 sin ejemplares")
    void c2_sinEjemplares() {
        // Arrange
        when(libroRepository.findById(LIBRO_ID)).thenReturn(Optional.of(libroCon(0)));
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarPrestamo(ESTUDIANTE_ID, LIBRO_ID));
        // Assert
        assertEquals("El libro no tiene ejemplares disponibles", ex.getMessage());
    }

    @Test
    @DisplayName("C3 registrarPrestamo: 1-2-4-5-7-8-9-15 estudiante inexistente o INACTIVO")
    void c3_estudianteNoActivo() {
        // Arrange
        when(libroRepository.findById(LIBRO_ID)).thenReturn(Optional.of(libroCon(5)));
        when(estudianteRepository.findByIdAndEstado(ESTUDIANTE_ID, EstadoEstudiante.ACTIVO))
                .thenReturn(Optional.empty());
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarPrestamo(ESTUDIANTE_ID, LIBRO_ID));
        // Assert
        assertEquals("El estudiante no existe o no está ACTIVO", ex.getMessage());
    }

    @Test
    @DisplayName("C4 registrarPrestamo: 1-2-4-5-7-8-10-11-12-15 ya tiene 3 préstamos activos")
    void c4_limiteDePrestamos() {
        // Arrange
        when(libroRepository.findById(LIBRO_ID)).thenReturn(Optional.of(libroCon(5)));
        when(estudianteRepository.findByIdAndEstado(ESTUDIANTE_ID, EstadoEstudiante.ACTIVO))
                .thenReturn(Optional.of(estudiante));
        when(prestamoRepository.countByEstudianteIdAndEstado(ESTUDIANTE_ID, EstadoPrestamo.ACTIVO)).thenReturn(3L);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarPrestamo(ESTUDIANTE_ID, LIBRO_ID));
        // Assert
        assertEquals("El estudiante ya tiene 3 préstamos activos", ex.getMessage());
    }

    @Test
    @DisplayName("C5 registrarPrestamo: 1-2-4-5-7-8-10-11-13-14-15 préstamo exitoso")
    void c5_prestamoExitoso() {
        // Arrange
        Libro libro = libroCon(5);
        when(libroRepository.findById(LIBRO_ID)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findByIdAndEstado(ESTUDIANTE_ID, EstadoEstudiante.ACTIVO))
                .thenReturn(Optional.of(estudiante));
        when(prestamoRepository.countByEstudianteIdAndEstado(ESTUDIANTE_ID, EstadoPrestamo.ACTIVO)).thenReturn(2L);
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo prestamo = servicio.registrarPrestamo(ESTUDIANTE_ID, LIBRO_ID);
        // Assert
        assertEquals(EstadoPrestamo.ACTIVO, prestamo.getEstado());
        assertEquals(4, libro.getEjemplaresDisponibles());
        assertEquals(LocalDate.now(), prestamo.getFechaPrestamo());
    }

    // ---------------- devolverLibro ----------------

    @Test
    @DisplayName("C1 devolverLibro: 1-2-3-9 préstamo no existe")
    void c1_devolucionPrestamoNoExiste() {
        // Arrange
        when(prestamoRepository.findById(99L)).thenReturn(Optional.empty());
        // Act
        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.devolverLibro(99L));
        // Assert
        assertEquals("El préstamo no existe", ex.getMessage());
    }

    @Test
    @DisplayName("C2 devolverLibro: 1-2-4-5-6-9 préstamo ya DEVUELTO")
    void c2_devolucionPrestamoYaDevuelto() {
        // Arrange
        Prestamo prestamo = new Prestamo(estudiante, libroCon(4), LocalDate.now(), EstadoPrestamo.DEVUELTO);
        when(prestamoRepository.findById(5L)).thenReturn(Optional.of(prestamo));
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.devolverLibro(5L));
        // Assert
        assertEquals("El préstamo ya fue devuelto", ex.getMessage());
    }

    @Test
    @DisplayName("C3 devolverLibro: 1-2-4-5-7-8-9 devolución exitosa")
    void c3_devolucionExitosa() {
        // Arrange
        Libro libro = libroCon(4);
        Prestamo prestamo = new Prestamo(estudiante, libro, LocalDate.now(), EstadoPrestamo.ACTIVO);
        when(prestamoRepository.findById(5L)).thenReturn(Optional.of(prestamo));
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo devuelto = servicio.devolverLibro(5L);
        // Assert
        assertEquals(EstadoPrestamo.DEVUELTO, devuelto.getEstado());
        assertEquals(5, libro.getEjemplaresDisponibles());
    }
}
