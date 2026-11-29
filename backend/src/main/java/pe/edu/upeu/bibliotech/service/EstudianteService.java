package pe.edu.upeu.bibliotech.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.bibliotech.dto.EstudianteRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.EstadoEstudiante;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class EstudianteService {

    private static final Pattern DNI_VALIDO = Pattern.compile("\\d{8}");

    private final EstudianteRepository estudianteRepository;

    public EstudianteService(EstudianteRepository estudianteRepository) {
        this.estudianteRepository = estudianteRepository;
    }

    @Transactional(readOnly = true)
    public List<Estudiante> listar() {
        return estudianteRepository.findAll();
    }

    /** RN-02: DNI obligatorio, único y de 8 dígitos; nombre obligatorio; nace ACTIVO. */
    @Transactional
    public Estudiante registrar(EstudianteRequest datos) {
        // Hallazgo H2c: se normalizan los espacios antes de validar
        String dni = datos.dni() == null ? null : datos.dni().strip();
        String nombre = datos.nombre() == null ? null : datos.nombre().strip();
        if (dni == null || dni.isEmpty()) {
            throw new ReglaNegocioException("El DNI es obligatorio");
        }
        if (!DNI_VALIDO.matcher(dni).matches()) {
            throw new ReglaNegocioException("El DNI debe tener exactamente 8 dígitos");
        }
        if (nombre == null || nombre.isEmpty()) {
            throw new ReglaNegocioException("El nombre es obligatorio");
        }
        if (estudianteRepository.existsByDni(dni)) {
            throw new RecursoDuplicadoException("Ya existe un estudiante con el DNI " + dni);
        }
        Estudiante estudiante = new Estudiante(dni, nombre);
        estudiante.setEstado(EstadoEstudiante.ACTIVO);
        return estudianteRepository.save(estudiante);
    }
}
