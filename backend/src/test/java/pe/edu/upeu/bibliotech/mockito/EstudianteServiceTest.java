package pe.edu.upeu.bibliotech.mockito;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upeu.bibliotech.dto.EstudianteRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.service.EstudianteService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudianteServiceTest {

    @Mock
    private EstudianteRepository estudianteRepository;

    @InjectMocks
    private EstudianteService estudianteService;

    @Test
    @DisplayName("DNI duplicado: nunca guarda")
    void registrar_dniDuplicado_nuncaGuarda() {
        // Arrange
        when(estudianteRepository.existsByDni("70123456")).thenReturn(true);
        // Act
        assertThrows(RecursoDuplicadoException.class,
                () -> estudianteService.registrar(new EstudianteRequest("70123456", "María Quispe")));
        // Assert
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registro válido: guarda un estudiante ACTIVO")
    void registrar_valido_guardaActivo() {
        // Arrange
        when(estudianteRepository.existsByDni("70123456")).thenReturn(false);
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        estudianteService.registrar(new EstudianteRequest("70123456", "María Quispe"));
        // Assert
        ArgumentCaptor<Estudiante> captor = ArgumentCaptor.forClass(Estudiante.class);
        verify(estudianteRepository).save(captor.capture());
        assertEquals(EstadoEstudiante.ACTIVO, captor.getValue().getEstado());
    }

    @Test
    @DisplayName("Listar delega en findAll")
    void listar_delega() {
        // Arrange
        when(estudianteRepository.findAll()).thenReturn(List.of());
        // Act
        estudianteService.listar();
        // Assert
        verify(estudianteRepository).findAll();
    }
}
