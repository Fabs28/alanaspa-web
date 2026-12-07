package pe.upn.alanaspa.controller;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.UsuarioRepository;

/**
 * CRUD de Clientes (administrador). API REST consumida por Angular.
 * Misma estructura que AdminServicioController.
 */
@RestController
@RequestMapping("/api/admin/clientes")
public class AdminClienteController {

    private final ClienteRepository clienteRepo;
    private final NegocioRepository negocioRepo;
    private final UsuarioRepository usuarioRepo;

    public AdminClienteController(ClienteRepository clienteRepo, NegocioRepository negocioRepo,
                                  UsuarioRepository usuarioRepo) {
        this.clienteRepo = clienteRepo;
        this.negocioRepo = negocioRepo;
        this.usuarioRepo = usuarioRepo;
    }

    // READ: listado (los más recientes primero, así se ven arriba las clientas que se acaban de registrar)
    @GetMapping
    public List<Cliente> listar() {
        java.util.Set<String> conCuenta = new java.util.HashSet<>(usuarioRepo.correosDeClientes());
        List<Cliente> lista = clienteRepo.findAll(Sort.by(Sort.Direction.DESC, "idCliente"));
        lista.forEach(c -> c.setConCuenta(c.getCorreo() != null
                && conCuenta.contains(c.getCorreo().toLowerCase(java.util.Locale.ROOT))));
        return lista;
    }

    // UPDATE: obtener un cliente para llenar el formulario
    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Integer id) {
        return clienteRepo.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "El cliente no existe."));
    }

    // CREATE
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Cliente cliente) {
        cliente.setIdCliente(null);
        return guardar(cliente);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Cliente cliente) {
        cliente.setIdCliente(id);
        return guardar(cliente);
    }

    // CREATE + UPDATE: validacion y guardado (si trae idCliente actualiza, si no, inserta)
    private ResponseEntity<?> guardar(Cliente cliente) {
        cliente.setActivo(Boolean.TRUE.equals(cliente.getActivo()));
        cliente.setNombres(limpiar(cliente.getNombres()));
        cliente.setApellidos(limpiar(cliente.getApellidos()));
        cliente.setTelefono(limpiar(cliente.getTelefono()));
        cliente.setCorreo(limpiar(cliente.getCorreo()));

        boolean esNuevo = cliente.getIdCliente() == null;

        // El negocio: en alta se toma el unico negocio; en edicion se conserva el del cliente
        Cliente destino;
        if (esNuevo) {
            destino = cliente;
            destino.setNegocio(negocioRepo.findAll().stream().findFirst().orElse(null));
        } else {
            destino = clienteRepo.findById(cliente.getIdCliente()).orElse(null);
            if (destino == null) {
                return error(HttpStatus.NOT_FOUND, "El cliente no existe.");
            }
        }
        Negocio negocio = destino.getNegocio();

        // Validaciones
        String error = null;
        if (negocio == null) {
            error = "No hay un negocio registrado.";
        } else if (cliente.getNombres() == null) {
            error = "El nombre es obligatorio.";
        } else if (cliente.getTelefono() == null) {
            error = "El teléfono es obligatorio.";
        } else if (esNuevo
                ? clienteRepo.existsByNegocio_IdNegocioAndTelefono(negocio.getIdNegocio(), cliente.getTelefono())
                : clienteRepo.existsByNegocio_IdNegocioAndTelefonoAndIdClienteNot(
                        negocio.getIdNegocio(), cliente.getTelefono(), cliente.getIdCliente())) {
            error = "Ya existe un cliente con ese teléfono.";
        }
        if (error != null) {
            return error(HttpStatus.BAD_REQUEST, error);
        }

        if (!esNuevo) {
            destino.setNombres(cliente.getNombres());
            destino.setApellidos(cliente.getApellidos());
            destino.setTelefono(cliente.getTelefono());
            destino.setCorreo(cliente.getCorreo());
            destino.setActivo(cliente.getActivo());
        }
        clienteRepo.save(destino);
        return ResponseEntity.ok(Map.of("mensaje",
                esNuevo ? "Cliente creado correctamente." : "Cliente actualizado correctamente."));
    }

    // DELETE logico: activar / desactivar
    @PatchMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Integer id) {
        return clienteRepo.findById(id).<ResponseEntity<?>>map(c -> {
            c.setActivo(!Boolean.TRUE.equals(c.getActivo()));
            clienteRepo.save(c);
            return ResponseEntity.ok(Map.of("mensaje", c.getActivo() ? "Cliente activado." : "Cliente desactivado."));
        }).orElseGet(() -> error(HttpStatus.NOT_FOUND, "El cliente no existe."));
    }

    // DELETE fisico: falla si el cliente tiene reservas (o si el usuario de BD no tiene DELETE)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        try {
            clienteRepo.deleteById(id);
            return ResponseEntity.ok(Map.of("mensaje", "Cliente eliminado."));
        } catch (DataAccessException e) {
            return error(HttpStatus.CONFLICT,
                    "No se puede eliminar: el cliente tiene reservas asociadas. Usa 'Desactivar'.");
        }
    }

    private ResponseEntity<?> error(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", mensaje));
    }

    /** Recorta espacios y convierte vacio en null. */
    private String limpiar(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }
}
