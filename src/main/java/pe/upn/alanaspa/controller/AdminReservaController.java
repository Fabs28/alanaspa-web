package pe.upn.alanaspa.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.service.ReservaService;

/** Reservas (administradora): HU13 registrar las reservas de WhatsApp y HU14 verlas / gestionarlas. */
@RestController
@RequestMapping("/api/admin/reservas")
public class AdminReservaController {

    private final ReservaService service;

    public AdminReservaController(ReservaService service) {
        this.service = service;
    }

    // READ: agenda completa (o solo las de un cliente: ?cliente=ID)
    @GetMapping
    public List<ReservaDto> listar(@RequestParam(required = false) Integer cliente) {
        return service.listar(cliente);
    }

    // READ: una reserva + su historial de estados
    @GetMapping("/{id}")
    public ReservaDto.Detalle obtener(@PathVariable Integer id) {
        return service.detalle(id);
    }

    // CREATE
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody ReservaDto.Request req) {
        ReservaDto r = service.guardar(null, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("mensaje", "Reserva registrada correctamente.", "idReserva", r.idReserva()));
    }

    // UPDATE (solo pendiente / confirmada)
    @PutMapping("/{id}")
    public Map<String, String> actualizar(@PathVariable Integer id, @RequestBody ReservaDto.Request req) {
        service.guardar(id, req);
        return Map.of("mensaje", "Reserva actualizada correctamente.");
    }

    // Cambio de estado: confirmar, completar, no asistió, cancelar
    @PatchMapping("/{id}/estado")
    public Map<String, String> cambiarEstado(@PathVariable Integer id, @RequestBody ReservaDto.CambioEstado body) {
        ReservaDto r = service.cambiarEstado(id, body.estado());
        return Map.of("mensaje", "Reserva " + texto(r.estado()) + ".");
    }

    private static String texto(String estado) {
        return switch (estado) {
            case "confirmada" -> "confirmada";
            case "completada" -> "marcada como completada";
            case "cancelada" -> "cancelada";
            case "no_asistio" -> "marcada como no asistió";
            default -> "actualizada";
        };
    }
}
