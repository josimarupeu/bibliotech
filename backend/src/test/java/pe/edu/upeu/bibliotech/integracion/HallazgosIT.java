package pe.edu.upeu.bibliotech.integracion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.repository.PrestamoRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de regresión de los defectos documentados en docs/hallazgos.md. */
@SpringBootTest
@AutoConfigureMockMvc
class HallazgosIT {

    @Autowired
    private MockMvc mockMvc;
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

    @Test
    @DisplayName("H1 POST /api/prestamos con cuerpo vacío debe responder 400, no 500")
    void h1_prestamoSinIds_debeResponder400() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El id del estudiante es obligatorio"));
    }

    @Test
    @DisplayName("H1b POST /api/prestamos sin libroId debe responder 400, no 500")
    void h1b_prestamoSinLibro_debeResponder400() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content("{\"estudianteId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El id del libro es obligatorio"));
    }

    @Test
    @DisplayName("H2 un ISBN con espacios alrededor es el mismo ISBN: debe dar 409")
    void h2_isbnConEspacios_esDuplicado() throws Exception {
        String libro = "{\"isbn\":\"%s\",\"titulo\":\"Programación Java\",\"autor\":\"Juan Pérez\",\"ejemplaresDisponibles\":5}";
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content(libro.formatted("978001")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content(libro.formatted(" 978001 ")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("H2b el ISBN, título y autor se guardan sin espacios sobrantes")
    void h2b_camposSeGuardanNormalizados() throws Exception {
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\" 978777 \",\"titulo\":\" Java \",\"autor\":\" Juan \",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isbn").value("978777"))
                .andExpect(jsonPath("$.titulo").value("Java"))
                .andExpect(jsonPath("$.autor").value("Juan"));
    }

    @Test
    @DisplayName("H2c un DNI con espacios alrededor es el mismo DNI: debe dar 409")
    void h2c_dniConEspacios_esDuplicado() throws Exception {
        mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dni\":\"70123456\",\"nombre\":\"Ana\"}")).andExpect(status().isCreated());
        mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dni\":\" 70123456 \",\"nombre\":\"Ana\"}")).andExpect(status().isConflict());
    }
}
