package pe.edu.upeu.bibliotech.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import pe.edu.upeu.bibliotech.model.Estudiante;
import pe.edu.upeu.bibliotech.model.Libro;
import pe.edu.upeu.bibliotech.repository.EstudianteRepository;
import pe.edu.upeu.bibliotech.repository.LibroRepository;

import java.util.List;

/** Datos de ejemplo SOLO en el perfil dev (H2 en memoria), para que la interfaz no arranque vacía. */
@Configuration
@Profile("dev")
public class DatosDemo {

    @Bean
    CommandLineRunner cargarDatosDemo(LibroRepository libros, EstudianteRepository estudiantes) {
        return args -> {
            if (libros.count() > 0) {
                return;
            }
            libros.saveAll(List.of(
                    new Libro("9786123170011", "Ingeniería de Software", "Ian Sommerville", 3),
                    new Libro("9780132350884", "Clean Code", "Robert C. Martin", 2),
                    new Libro("9780321125217", "Domain-Driven Design", "Eric Evans", 1),
                    new Libro("9780134757599", "Refactoring", "Martin Fowler", 0),
                    new Libro("9781617294945", "Spring in Action", "Craig Walls", 4)));
            estudiantes.saveAll(List.of(
                    new Estudiante("70123456", "María Quispe Mamani"),
                    new Estudiante("71234567", "Luis Huamán Condori"),
                    new Estudiante("72345678", "Rosa Apaza Ticona")));
        };
    }
}
