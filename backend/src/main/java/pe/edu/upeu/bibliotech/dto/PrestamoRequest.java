package pe.edu.upeu.bibliotech.dto;

import jakarta.validation.constraints.NotNull;

/** Hallazgo H1: sin @NotNull, un id nulo llegaba a findById(null) y producía un 500. */
public record PrestamoRequest(
        @NotNull(message = "El id del estudiante es obligatorio") Long estudianteId,
        @NotNull(message = "El id del libro es obligatorio") Long libroId) {
}
