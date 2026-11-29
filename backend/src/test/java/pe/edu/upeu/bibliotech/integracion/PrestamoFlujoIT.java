package pe.edu.upeu.bibliotech.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.repository.PrestamoRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Flujo completo sobre H2 en memoria (contexto Spring real, repositorios reales). */
@SpringBootTest
@AutoConfigureMockMvc
class PrestamoFlujoIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private PrestamoRepository prestamoRepository;
    @Autowired
    private LibroRepository libroRepository;
    @Autowired
    private EstudianteRepository estudianteRepository;

    @BeforeEach
    void limpiar() {
        prestamoRepository.deleteAll();
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
    }

    private long crearLibro(String isbn, int ejemplares) throws Exception {
        String json = "{\"isbn\":\"" + isbn + "\",\"titulo\":\"Programación Java\",\"autor\":\"Juan Pérez\","
                + "\"ejemplaresDisponibles\":" + ejemplares + "}";
        String respuesta = mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("id").asLong();
    }

    private long crearEstudiante(String dni) throws Exception {
        String json = "{\"dni\":\"" + dni + "\",\"nombre\":\"María Quispe\"}";
        String respuesta = mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("id").asLong();
    }

    private String cuerpoPrestamo(long estudianteId, long libroId) {
        return "{\"estudianteId\":" + estudianteId + ",\"libroId\":" + libroId + "}";
    }

    private int ejemplaresDe(long libroId) throws Exception {
        String r = mockMvc.perform(get("/api/libros/" + libroId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(r).get("ejemplaresDisponibles").asInt();
    }

    @Test
    @DisplayName("Prestar baja un ejemplar y el préstamo queda ACTIVO")
    void prestar_bajaUnEjemplar() throws Exception {
        // Arrange
        long libroId = crearLibro("978001", 2);
        long estudianteId = crearEstudiante("70123456");
        // Act
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPrestamo(estudianteId, libroId)))
                // Assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.libro.ejemplaresDisponibles").value(1));
        assertEquals(1, ejemplaresDe(libroId));
    }

    @Test
    @DisplayName("Sin ejemplares el préstamo se rechaza con 400")
    void prestar_sinEjemplares_400() throws Exception {
        // Arrange
        long libroId = crearLibro("978002", 1);
        long estudianteId = crearEstudiante("70123457");
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoPrestamo(estudianteId, libroId))).andExpect(status().isCreated());
        // Act / Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPrestamo(estudianteId, libroId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El libro no tiene ejemplares disponibles"));
        assertEquals(0, ejemplaresDe(libroId));
    }

    @Test
    @DisplayName("Devolver restituye el ejemplar y el préstamo pasa a DEVUELTO")
    void devolver_restituyeEjemplar() throws Exception {
        // Arrange
        long libroId = crearLibro("978003", 1);
        long estudianteId = crearEstudiante("70123458");
        String r = mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoPrestamo(estudianteId, libroId))).andReturn().getResponse().getContentAsString();
        JsonNode prestamo = objectMapper.readTree(r);
        // Act
        mockMvc.perform(put("/api/prestamos/" + prestamo.get("id").asLong() + "/devolucion"))
                // Assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"));
        assertEquals(1, ejemplaresDe(libroId));
    }

    @Test
    @DisplayName("Estudiante INACTIVO se rechaza con 400")
    void prestar_estudianteInactivo_400() throws Exception {
        // Arrange
        long libroId = crearLibro("978004", 3);
        long estudianteId = crearEstudiante("70123459");
        Estudiante e = estudianteRepository.findById(estudianteId).orElseThrow();
        e.setEstado(EstadoEstudiante.INACTIVO);
        estudianteRepository.save(e);
        // Act / Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPrestamo(estudianteId, libroId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El estudiante no existe o no está ACTIVO"));
        assertEquals(3, ejemplaresDe(libroId));
    }

    @Test
    @DisplayName("Cuarto préstamo activo del mismo estudiante se rechaza")
    void prestar_cuartoPrestamo_400() throws Exception {
        // Arrange
        long estudianteId = crearEstudiante("70123460");
        for (int i = 0; i < 3; i++) {
            long libroId = crearLibro("97810" + i, 1);
            mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                    .content(cuerpoPrestamo(estudianteId, libroId))).andExpect(status().isCreated());
        }
        long cuarto = crearLibro("978109", 1);
        // Act / Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPrestamo(estudianteId, cuarto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El estudiante ya tiene 3 préstamos activos"));
    }

    @Test
    @DisplayName("Libro inexistente → 404; devolver préstamo inexistente → 404; devolver dos veces → 400")
    void erroresDePrestamo() throws Exception {
        long estudianteId = crearEstudiante("70123461");
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPrestamo(estudianteId, 999999)))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/prestamos/999999/devolucion"))
                .andExpect(status().isNotFound());

        long libroId = crearLibro("978005", 1);
        String r = mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoPrestamo(estudianteId, libroId))).andReturn().getResponse().getContentAsString();
        long prestamoId = objectMapper.readTree(r).get("id").asLong();
        mockMvc.perform(get("/api/prestamos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(prestamoId))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));
        mockMvc.perform(put("/api/prestamos/" + prestamoId + "/devolucion")).andExpect(status().isOk());
        mockMvc.perform(put("/api/prestamos/" + prestamoId + "/devolucion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El préstamo ya fue devuelto"));
        assertEquals(1, ejemplaresDe(libroId));
    }

    @Test
    @DisplayName("Estudiantes: alta 201, duplicado 409, DNI inválido 400 y listado 200")
    void estudiantes() throws Exception {
        crearEstudiante("70123462");
        mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"70123462\",\"nombre\":\"Otro\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"123\",\"nombre\":\"Otro\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/estudiantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].dni").value("70123462"));
    }
}
