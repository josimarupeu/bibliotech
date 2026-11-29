package pe.edu.upeu.bibliotech.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upeu.bibliotech.dto.LibroRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.EstadoLibro;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.service.LibroService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * RN-01 Registrar libro. Casos CP01–CP08 (docs/casos_prueba_RN01.csv).
 * Datos base: ISBN 978001, "Programación Java", "Juan Pérez", 5 ejemplares.
 */
@ExtendWith(MockitoExtension.class)
class LibroReglasTest {

    private static final String ISBN = "978001";
    private static final String TITULO = "Programación Java";
    private static final String AUTOR = "Juan Pérez";

    @Mock
    private LibroRepository libroRepository;

    private LibroService servicio;

    @BeforeEach
    void preparar() {
        servicio = new LibroService(libroRepository);
    }

    @Test
    @DisplayName("CP01 Libro válido se registra y queda DISPONIBLE")
    void cp01_libroValido_seRegistra() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, AUTOR, 5);
        when(libroRepository.existsByIsbn(ISBN)).thenReturn(false);
        when(libroRepository.save(any(Libro.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Libro libro = servicio.registrar(datos);
        // Assert
        assertEquals(ISBN, libro.getIsbn());
        assertEquals(TITULO, libro.getTitulo());
        assertEquals(AUTOR, libro.getAutor());
        assertEquals(5, libro.getEjemplaresDisponibles());
        assertEquals(EstadoLibro.DISPONIBLE, libro.getEstado());
    }

    @Test
    @DisplayName("CP02 ISBN vacío se rechaza")
    void cp02_isbnVacio_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest("", TITULO, AUTOR, 5);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El ISBN es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("CP02b ISBN nulo se rechaza")
    void cp02b_isbnNulo_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(null, TITULO, AUTOR, 5);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El ISBN es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("CP03 ISBN duplicado se rechaza con conflicto")
    void cp03_isbnDuplicado_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, AUTOR, 5);
        when(libroRepository.existsByIsbn(ISBN)).thenReturn(true);
        // Act
        RecursoDuplicadoException ex = assertThrows(RecursoDuplicadoException.class, () -> servicio.registrar(datos));
        // Assert
        assertThat(ex.getMessage()).contains(ISBN);
    }

    @Test
    @DisplayName("CP04 Título vacío se rechaza")
    void cp04_tituloVacio_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, "   ", AUTOR, 5);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El título es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("CP05 Autor vacío se rechaza")
    void cp05_autorVacio_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, "", 5);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El autor es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("CP06 Ejemplares negativos se rechazan")
    void cp06_ejemplaresNegativos_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, AUTOR, -1);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertThat(ex.getMessage()).contains("mayores o iguales a 0");
    }

    @Test
    @DisplayName("CP06b Ejemplares nulos se rechazan")
    void cp06b_ejemplaresNulos_seRechaza() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, AUTOR, null);
        // Act / Assert
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
    }

    @Test
    @DisplayName("CP07 Borde: 0 ejemplares se registra como NO_DISPONIBLE")
    void cp07_bordeCeroEjemplares_noDisponible() {
        // Arrange
        LibroRequest datos = new LibroRequest(ISBN, TITULO, AUTOR, 0);
        when(libroRepository.existsByIsbn(ISBN)).thenReturn(false);
        when(libroRepository.save(any(Libro.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Libro libro = servicio.registrar(datos);
        // Assert
        assertEquals(0, libro.getEjemplaresDisponibles());
        assertEquals(EstadoLibro.NO_DISPONIBLE, libro.getEstado());
    }

    @Test
    @DisplayName("CP08 Borde: 1 ejemplar queda DISPONIBLE")
    void cp08_bordeUnEjemplar_disponible() {
        // Arrange
        Libro libro = new Libro(ISBN, TITULO, AUTOR, 1);
        // Act
        EstadoLibro estado = libro.getEstado();
        // Assert
        assertEquals(EstadoLibro.DISPONIBLE, estado);
    }
}
