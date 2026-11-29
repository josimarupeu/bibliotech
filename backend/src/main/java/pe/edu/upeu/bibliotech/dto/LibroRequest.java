package pe.edu.upeu.bibliotech.dto;

public record LibroRequest(String isbn, String titulo, String autor, Integer ejemplaresDisponibles) {
}
