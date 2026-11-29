package pe.edu.upeu.bibliotech.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.bibliotech.dto.LibroRequest;
import pe.edu.upeu.bibliotech.exception.RecursoDuplicadoException;
import pe.edu.upeu.bibliotech.exception.RecursoNoEncontradoException;
import pe.edu.upeu.bibliotech.exception.ReglaNegocioException;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.repository.LibroRepository;

import java.util.List;

@Service
public class LibroService {

    private final LibroRepository libroRepository;

    public LibroService(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    @Transactional(readOnly = true)
    public List<Libro> listar() {
        return libroRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Libro buscarPorId(Long id) {
        return libroRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el libro con id " + id));
    }

    /** RN-01: ISBN obligatorio y único; título y autor obligatorios; ejemplares >= 0. */
    @Transactional
    public Libro registrar(LibroRequest datos) {
        // Hallazgo H2: se normaliza antes de validar para que " 978001 " y "978001" sean el mismo ISBN
        String isbn = limpiar(datos.isbn());
        String titulo = limpiar(datos.titulo());
        String autor = limpiar(datos.autor());
        if (estaVacio(isbn)) {
            throw new ReglaNegocioException("El ISBN es obligatorio");
        }
        if (estaVacio(titulo)) {
            throw new ReglaNegocioException("El título es obligatorio");
        }
        if (estaVacio(autor)) {
            throw new ReglaNegocioException("El autor es obligatorio");
        }
        if (datos.ejemplaresDisponibles() == null || datos.ejemplaresDisponibles() < 0) {
            throw new ReglaNegocioException("Los ejemplares disponibles deben ser mayores o iguales a 0");
        }
        if (libroRepository.existsByIsbn(isbn)) {
            throw new RecursoDuplicadoException("Ya existe un libro con el ISBN " + isbn);
        }
        Libro libro = new Libro(isbn, titulo, autor, datos.ejemplaresDisponibles());
        return libroRepository.save(libro);
    }

    private static String limpiar(String valor) {
        return valor == null ? null : valor.strip();
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isEmpty();
    }
}
