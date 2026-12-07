package pe.upn.alanaspa.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.service.ReservaService;

/**
 * Cuenta de la clienta: HU07 ver sus reservas, HU08 cancelar, HU09 historial.
 * Sus reservas son las de los clientes cuyo correo coincide con el de su cuenta.
 */
@RestController
@RequestMapping("/api/cliente")
public class ClienteReservaController {

    private final ReservaService service;

    public ClienteReservaController(ReservaService service) {
        this.service = service;
    }

    @GetMapping("/reservas")
    public List<ReservaDto> mias(Authentication auth) {
        return service.delCliente(auth.getName());
    }

    @PatchMapping("/reservas/{id}/cancelar")
    public Map<String, String> cancelar(@PathVariable Integer id, Authentication auth) {
        service.cancelarDelCliente(id, auth.getName());
        return Map.of("mensaje", "Tu reserva fue cancelada.");
    }
}
