package pe.edu.upeu.bibliotech.exception;

/** Violación de una regla de negocio o dato inválido: HTTP 400. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
