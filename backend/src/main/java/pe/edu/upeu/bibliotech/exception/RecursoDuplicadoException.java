package pe.edu.upeu.bibliotech.exception;

/** Clave única repetida (ISBN, DNI): HTTP 409. */
public class RecursoDuplicadoException extends RuntimeException {
    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
