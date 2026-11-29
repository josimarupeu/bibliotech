package pe.edu.upeu.bibliotech.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pe.edu.upeu.bibliotech.dto.PrestamoRequest;
import pe.edu.upeu.bibliotech.model.Prestamo;
import pe.edu.upeu.bibliotech.service.PrestamoService;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Prestamo registrar(@Valid @RequestBody PrestamoRequest datos) {
        return prestamoService.registrarPrestamo(datos.estudianteId(), datos.libroId());
    }

    @PutMapping("/{id}/devolucion")
    public Prestamo devolver(@PathVariable Long id) {
        return prestamoService.devolverLibro(id);
    }
}
