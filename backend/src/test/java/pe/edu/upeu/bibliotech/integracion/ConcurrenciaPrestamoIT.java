package pe.edu.upeu.bibliotech.integracion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pe.edu.upeu.bibliotech.model.EstadoPrestamo;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.repository.PrestamoRepository;
import pe.edu.upeu.bibliotech.service.PrestamoService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Hallazgo H3: préstamos simultáneos del último ejemplar.
 * Varios hilos (un estudiante distinto cada uno) llaman a registrarPrestamo() en el mismo instante.
 */
@SpringBootTest
class ConcurrenciaPrestamoIT {

    private static final int HILOS = 10;

    @Autowired
    private PrestamoService prestamoService;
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
    @DisplayName("H3 con 1 ejemplar y 10 préstamos simultáneos solo se aprueba 1 y el stock queda en 0")
    void h3_ultimoEjemplar_soloUnPrestamo() throws Exception {
        // Arrange: un libro con un solo ejemplar y 10 estudiantes ACTIVOS
        Long libroId = libroRepository.save(new Libro("H3-001", "Último ejemplar", "Autor", 1)).getId();
        List<Long> estudianteIds = new ArrayList<>();
        for (int i = 0; i < HILOS; i++) {
            estudianteIds.add(estudianteRepository.save(new Estudiante(String.format("6%07d", i), "Lector " + i)).getId());
        }
        CyclicBarrier largada = new CyclicBarrier(HILOS); // todos arrancan a la vez
        ExecutorService pool = Executors.newFixedThreadPool(HILOS);

        // Act
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (Long estudianteId : estudianteIds) {
            resultados.add(pool.submit(() -> {
                largada.await(10, TimeUnit.SECONDS);
                try {
                    prestamoService.registrarPrestamo(estudianteId, libroId);
                    return true;
                } catch (RuntimeException rechazo) {
                    return false;
                }
            }));
        }
        int aprobados = 0;
        for (Future<Boolean> r : resultados) {
            if (r.get(30, TimeUnit.SECONDS)) {
                aprobados++;
            }
        }
        pool.shutdown();

        // Assert
        long prestamosActivos = prestamoRepository.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPrestamo.ACTIVO).count();
        int stock = libroRepository.findById(libroId).orElseThrow().getEjemplaresDisponibles();
        assertEquals(1, aprobados, "préstamos aprobados");
        assertEquals(1, prestamosActivos, "préstamos guardados para un solo ejemplar");
        assertEquals(0, stock, "ejemplares restantes");
    }
}
