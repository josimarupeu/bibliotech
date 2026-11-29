package pe.edu.upeu.bibliotech.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.Estudiante;

import java.util.Optional;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {
    boolean existsByDni(String dni);

    /** Una sola consulta responde "existe y esta ACTIVO" (una condicion simple en el servicio). */
    Optional<Estudiante> findByIdAndEstado(Long id, EstadoEstudiante estado);
}
