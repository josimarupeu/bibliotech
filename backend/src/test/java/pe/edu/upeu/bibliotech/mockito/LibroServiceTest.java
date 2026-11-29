package pe.edu.upeu.bibliotech.mockito;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upeu.bibliotech.dto.LibroRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.RecursoNoEncontradoException;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.service.LibroService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibroServiceTest {

    @Mock
    private LibroRepository libroRepository;

    @InjectMocks
    private LibroService libroService;

    @Test
    @DisplayName("ISBN duplicado: consulta existsByIsbn y nunca guarda")
    void registrar_isbnDuplicado_nuncaGuarda() {
        // Arrange
        when(libroRepository.existsByIsbn("978001")).thenReturn(true);
        // Act
        assertThrows(RecursoDuplicadoException.class,
                () -> libroService.registrar(new LibroRequest("978001", "Programación Java", "Juan Pérez", 5)));
        // Assert
        verify(libroRepository).existsByIsbn("978001");
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Datos inválidos: ni siquiera consulta duplicados")
    void registrar_datosInvalidos_noConsultaRepositorio() {
        // Arrange
        LibroRequest datos = new LibroRequest("", "Programación Java", "Juan Pérez", 5);
        // Act
        assertThrows(RuntimeException.class, () -> libroService.registrar(datos));
        // Assert
        verifyNoInteractions(libroRepository);
    }

    @Test
    @DisplayName("Registro válido: guarda una vez")
    void registrar_valido_guardaUnaVez() {
        // Arrange
        when(libroRepository.existsByIsbn("978001")).thenReturn(false);
        when(libroRepository.save(any(Libro.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        libroService.registrar(new LibroRequest("978001", "Programación Java", "Juan Pérez", 5));
        // Assert
        verify(libroRepository, times(1)).save(any(Libro.class));
    }

    @Test
    @DisplayName("Listar delega en findAll")
    void listar_delegaEnRepositorio() {
        // Arrange
        when(libroRepository.findAll()).thenReturn(List.of(new Libro("1", "A", "B", 1)));
        // Act
        List<Libro> libros = libroService.listar();
        // Assert
        assertEquals(1, libros.size());
        verify(libroRepository).findAll();
    }

    @Test
    @DisplayName("Buscar por id inexistente lanza 404")
    void buscarPorId_inexistente_lanza() {
        // Arrange
        when(libroRepository.findById(5L)).thenReturn(Optional.empty());
        // Act / Assert
        assertThrows(RecursoNoEncontradoException.class, () -> libroService.buscarPorId(5L));
    }

    @Test
    @DisplayName("Buscar por id existente devuelve el libro")
    void buscarPorId_existente_devuelve() {
        // Arrange
        Libro libro = new Libro("978001", "Programación Java", "Juan Pérez", 5);
        when(libroRepository.findById(5L)).thenReturn(Optional.of(libro));
        // Act
        Libro encontrado = libroService.buscarPorId(5L);
        // Assert
        assertSame(libro, encontrado);
    }
}
