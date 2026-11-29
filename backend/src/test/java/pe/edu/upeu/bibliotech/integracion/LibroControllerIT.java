package pe.edu.upeu.bibliotech.integracion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upeu.bibliotech.controller.LibroController;
import pe.edu.upeu.bibliotech.dto.LibroRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.RecursoNoEncontradoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.service.LibroService;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Capa web aislada: @WebMvcTest + MockMvc. El servicio se reemplaza con @MockitoBean
 * (en Spring Boot 3.4+ @MockBean está deprecado).
 */
@WebMvcTest(LibroController.class)
class LibroControllerIT {

    private static final String JSON_VALIDO =
            "{\"isbn\":\"978001\",\"titulo\":\"Programación Java\",\"autor\":\"Juan Pérez\",\"ejemplaresDisponibles\":5}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibroService libroService;

    private Libro libro(Long id, int ejemplares) {
        Libro l = new Libro("978001", "Programación Java", "Juan Pérez", ejemplares);
        l.setId(id);
        return l;
    }

    @Test
    @DisplayName("GET /api/libros → 200 con la lista y el estado calculado")
    void listar_200() throws Exception {
        // Arrange
        when(libroService.listar()).thenReturn(List.of(libro(1L, 5), libro(2L, 0)));
        // Act / Assert
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$[1].estado").value("NO_DISPONIBLE"));
    }

    @Test
    @DisplayName("GET /api/libros/{id} → 200")
    void buscar_200() throws Exception {
        // Arrange
        when(libroService.buscarPorId(1L)).thenReturn(libro(1L, 5));
        // Act / Assert
        mockMvc.perform(get("/api/libros/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("978001"));
    }

    @Test
    @DisplayName("GET /api/libros/{id} inexistente → 404 con mensaje")
    void buscar_404() throws Exception {
        // Arrange
        when(libroService.buscarPorId(99L)).thenThrow(new RecursoNoEncontradoException("No existe el libro con id 99"));
        // Act / Assert
        mockMvc.perform(get("/api/libros/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el libro con id 99"));
    }

    @Test
    @DisplayName("GET /api/libros/abc → 400 parámetro inválido")
    void buscar_idNoNumerico_400() throws Exception {
        mockMvc.perform(get("/api/libros/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Parámetro inválido: id"));
    }

    @Test
    @DisplayName("POST /api/libros válido → 201")
    void registrar_201() throws Exception {
        // Arrange
        when(libroService.registrar(any(LibroRequest.class))).thenReturn(libro(1L, 5));
        // Act / Assert
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    @DisplayName("POST /api/libros con ISBN vacío → 400")
    void registrar_400() throws Exception {
        // Arrange
        when(libroService.registrar(any(LibroRequest.class))).thenThrow(new ReglaNegocioException("El ISBN es obligatorio"));
        // Act / Assert
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"\",\"titulo\":\"T\",\"autor\":\"A\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ISBN es obligatorio"));
    }

    @Test
    @DisplayName("POST /api/libros con ISBN duplicado → 409")
    void registrar_409() throws Exception {
        // Arrange
        when(libroService.registrar(any(LibroRequest.class)))
                .thenThrow(new RecursoDuplicadoException("Ya existe un libro con el ISBN 978001"));
        // Act / Assert
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un libro con el ISBN 978001"));
    }

    @Test
    @DisplayName("POST /api/libros con JSON mal formado → 400 y no llama al servicio")
    void registrar_jsonMalFormado_400() throws Exception {
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content("{\"isbn\": \"978001\", "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la petición no es un JSON válido"));
        verify(libroService, never()).registrar(any());
    }

    @Test
    @DisplayName("Conflicto de concurrencia (bloqueo optimista) → 409 con mensaje")
    void conflictoConcurrencia_409() throws Exception {
        // Arrange
        when(libroService.listar()).thenThrow(
                new org.springframework.orm.ObjectOptimisticLockingFailureException(Libro.class, 1L));
        // Act / Assert
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "El libro fue modificado por otra operación al mismo tiempo; intente de nuevo"));
    }

    @Test
    @DisplayName("Error inesperado → 500 con mensaje genérico")
    void errorInesperado_500() throws Exception {
        // Arrange
        when(libroService.listar()).thenThrow(new IllegalStateException("fallo de BD"));
        // Act / Assert
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"));
    }
}
