package pe.edu.upeu.bibliotech.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.bibliotech.exception.RecursoNoEncontradoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.EstadoPrestamo;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.model.Prestamo;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;
import pe.edu.upeu.bibliotech.repository.PrestamoRepository;

import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * RN-03 y RN-04. Los comentarios // n numeran los nodos del grafo de flujo
 * (ver docs/camino-basico.md). Cada if tiene UNA condición simple.
 */
@Service
public class PrestamoService {

    public static final int MAXIMO_PRESTAMOS_ACTIVOS = 3;

    private final PrestamoRepository prestamoRepository;
    private final LibroRepository libroRepository;
    private final EstudianteRepository estudianteRepository;

    public PrestamoService(PrestamoRepository prestamoRepository,
                           LibroRepository libroRepository,
                           EstudianteRepository estudianteRepository) {
        this.prestamoRepository = prestamoRepository;
        this.libroRepository = libroRepository;
        this.estudianteRepository = estudianteRepository;
    }

    /** Lista todos los préstamos, del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public List<Prestamo> listar() {
        return prestamoRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    /** RN-03 Registrar préstamo. V(G) = 4 decisiones + 1 = 5. */
    @Transactional
    public Prestamo registrarPrestamo(Long estudianteId, Long libroId) {
        Optional<Libro> libroOpt = libroRepository.findById(libroId);                          // 1
        if (libroOpt.isEmpty()) {                                                               // 2  (D1)
            throw new RecursoNoEncontradoException("El libro no existe");                       // 3
        }
        Libro libro = libroOpt.get();                                                           // 4
        if (libro.getEjemplaresDisponibles() <= 0) {                                            // 5  (D2)
            throw new ReglaNegocioException("El libro no tiene ejemplares disponibles");        // 6
        }
        Optional<Estudiante> estudianteOpt =
                estudianteRepository.findByIdAndEstado(estudianteId, EstadoEstudiante.ACTIVO);  // 7
        if (estudianteOpt.isEmpty()) {                                                          // 8  (D3)
            throw new ReglaNegocioException("El estudiante no existe o no está ACTIVO");        // 9
        }
        long activos = prestamoRepository.countByEstudianteIdAndEstado(
                estudianteId, EstadoPrestamo.ACTIVO);                                           // 10
        if (activos >= MAXIMO_PRESTAMOS_ACTIVOS) {                                              // 11 (D4)
            throw new ReglaNegocioException("El estudiante ya tiene 3 préstamos activos");      // 12
        }
        libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() - 1);                   // 13
        libroRepository.save(libro);                                                            // 13
        Prestamo prestamo = new Prestamo(estudianteOpt.get(), libro,
                LocalDate.now(), EstadoPrestamo.ACTIVO);                                        // 14
        return prestamoRepository.save(prestamo);                                               // 14 -> 15 (fin)
    }

    /** RN-04 Devolver libro. V(G) = 2 decisiones + 1 = 3. */
    @Transactional
    public Prestamo devolverLibro(Long prestamoId) {
        Optional<Prestamo> prestamoOpt = prestamoRepository.findById(prestamoId);               // 1
        if (prestamoOpt.isEmpty()) {                                                            // 2 (D1)
            throw new RecursoNoEncontradoException("El préstamo no existe");                    // 3
        }
        Prestamo prestamo = prestamoOpt.get();                                                  // 4
        if (prestamo.getEstado() != EstadoPrestamo.ACTIVO) {                                    // 5 (D2)
            throw new ReglaNegocioException("El préstamo ya fue devuelto");                     // 6
        }
        Libro libro = prestamo.getLibro();                                                      // 7
        libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() + 1);                   // 7
        libroRepository.save(libro);                                                            // 7
        prestamo.setEstado(EstadoPrestamo.DEVUELTO);                                            // 8
        return prestamoRepository.save(prestamo);                                               // 8 -> 9 (fin)
    }
}
