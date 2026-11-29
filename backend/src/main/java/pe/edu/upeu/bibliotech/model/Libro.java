package pe.edu.upeu.bibliotech.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "libros")
public class Libro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private String autor;

    @Column(name = "ejemplares_disponibles", nullable = false)
    private Integer ejemplaresDisponibles;

    /**
     * Hallazgo H3: bloqueo optimista. Hibernate agrega "where version = ?" al UPDATE; si otra transacción
     * cambió el libro antes, el UPDATE no afecta filas y se lanza ObjectOptimisticLockingFailureException (409).
     * Tipo primitivo + default 0: la columna se puede agregar a una tabla existente en PostgreSQL.
     */
    @Version
    @ColumnDefault("0")
    @JsonIgnore
    private long version;

    public Libro() {
    }

    public Libro(String isbn, String titulo, String autor, Integer ejemplaresDisponibles) {
        this.isbn = isbn;
        this.titulo = titulo;
        this.autor = autor;
        this.ejemplaresDisponibles = ejemplaresDisponibles;
    }

    /** El estado NO se persiste: se calcula a partir de los ejemplares disponibles. */
    @Transient
    @JsonProperty("estado")
    public EstadoLibro getEstado() {
        return ejemplaresDisponibles != null && ejemplaresDisponibles > 0
                ? EstadoLibro.DISPONIBLE
                : EstadoLibro.NO_DISPONIBLE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public Integer getEjemplaresDisponibles() { return ejemplaresDisponibles; }
    public void setEjemplaresDisponibles(Integer ejemplaresDisponibles) { this.ejemplaresDisponibles = ejemplaresDisponibles; }
}
