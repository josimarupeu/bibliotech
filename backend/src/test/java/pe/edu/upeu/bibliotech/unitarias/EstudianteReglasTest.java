package pe.edu.upeu.bibliotech.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upeu.bibliotech.dto.EstudianteRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.service.EstudianteService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** RN-02 Registrar estudiante. */
@ExtendWith(MockitoExtension.class)
class EstudianteReglasTest {

    @Mock
    private EstudianteRepository estudianteRepository;

    private EstudianteService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EstudianteService(estudianteRepository);
    }

    @Test
    @DisplayName("RN02-01 Estudiante válido nace ACTIVO")
    void estudianteValido_naceActivo() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest("70123456", "María Quispe");
        when(estudianteRepository.existsByDni("70123456")).thenReturn(false);
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Estudiante estudiante = servicio.registrar(datos);
        // Assert
        assertEquals("70123456", estudiante.getDni());
        assertEquals(EstadoEstudiante.ACTIVO, estudiante.getEstado());
    }

    @Test
    @DisplayName("RN02-02 DNI vacío se rechaza")
    void dniVacio_seRechaza() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest(" ", "María Quispe");
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El DNI es obligatorio", ex.getMessage());
    }

    @ParameterizedTest(name = "RN02-03 DNI inválido \"{0}\" se rechaza")
    @ValueSource(strings = {"1234567", "123456789", "7012345A"})
    void dniSinOchoDigitos_seRechaza(String dni) {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest(dni, "María Quispe");
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El DNI debe tener exactamente 8 dígitos", ex.getMessage());
    }

    @Test
    @DisplayName("RN02-04 Nombre vacío se rechaza")
    void nombreVacio_seRechaza() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest("70123456", "");
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El nombre es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("RN02-06 DNI nulo se rechaza")
    void dniNulo_seRechaza() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest(null, "María Quispe");
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El DNI es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("RN02-07 Nombre nulo se rechaza")
    void nombreNulo_seRechaza() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest("70123456", null);
        // Act
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrar(datos));
        // Assert
        assertEquals("El nombre es obligatorio", ex.getMessage());
    }

    @Test
    @DisplayName("RN02-05 DNI duplicado se rechaza con conflicto")
    void dniDuplicado_seRechaza() {
        // Arrange
        EstudianteRequest datos = new EstudianteRequest("70123456", "María Quispe");
        when(estudianteRepository.existsByDni("70123456")).thenReturn(true);
        // Act / Assert
        assertThrows(RecursoDuplicadoException.class, () -> servicio.registrar(datos));
    }
}
