package pe.upn.alanaspa.controller;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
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

import pe.upn.alanaspa.model.CategoriaServicio;
import pe.upn.alanaspa.model.Servicio;
import pe.upn.alanaspa.repository.CategoriaServicioRepository;
import pe.upn.alanaspa.repository.ServicioRepository;

/**
 * CRUD de Servicios (administrador) - HU10 y HU11. API REST consumida por Angular.
 * Esta clase sirve de PLANTILLA para los demas CRUD (clientes, profesionales, reservas).
 */
@RestController
@RequestMapping("/api/admin/servicios")
public class AdminServicioController {

    private final ServicioRepository servicioRepo;
    private final CategoriaServicioRepository categoriaRepo;

    public AdminServicioController(ServicioRepository servicioRepo, CategoriaServicioRepository categoriaRepo) {
        this.servicioRepo = servicioRepo;
        this.categoriaRepo = categoriaRepo;
    }

    // READ: listado
    @GetMapping
    public List<Servicio> listar() {
        return servicioRepo.findAll();
    }

    // Categorías activas para el <select> del formulario
    @GetMapping("/categorias")
    public List<CategoriaServicio> categorias() {
        return categoriaRepo.findByActivoTrueOrderByIdCategoria();
    }

    // UPDATE: obtener un servicio para llenar el formulario
    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Integer id) {
        return servicioRepo.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "El servicio no existe."));
    }

    // CREATE
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Servicio servicio) {
        servicio.setIdServicio(null);
        return guardar(servicio, true);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Servicio servicio) {
        servicio.setIdServicio(id);
        return guardar(servicio, false);
    }

    // CREATE + UPDATE: validacion y guardado
    private ResponseEntity<?> guardar(Servicio servicio, boolean esNuevo) {
        Integer idCategoria = servicio.getCategoria() == null ? null : servicio.getCategoria().getIdCategoria();
        if (idCategoria == null || categoriaRepo.findById(idCategoria).isEmpty()) {
            return error(HttpStatus.BAD_REQUEST, "La categoría es obligatoria.");
        }
        servicio.setCategoria(categoriaRepo.findById(idCategoria).get());
        servicio.setActivo(Boolean.TRUE.equals(servicio.getActivo()));

        // Validacion basica
        boolean sinNombre = servicio.getNombre() == null || servicio.getNombre().isBlank();
        boolean sinPrecio = servicio.getPrecio() == null
                && (servicio.getPrecioDesde() == null || servicio.getPrecioHasta() == null);
        if (sinNombre || sinPrecio) {
            return error(HttpStatus.BAD_REQUEST, sinNombre
                    ? "El nombre es obligatorio."
                    : "Ingresa un precio, o un rango (desde y hasta).");
        }

        servicioRepo.save(servicio);
        return ResponseEntity.ok(Map.of("mensaje",
                esNuevo ? "Servicio creado correctamente." : "Servicio actualizado correctamente."));
    }

    // DELETE logico: activar / desactivar (el servicio deja de verse en la web publica)
    @PatchMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Integer id) {
        return servicioRepo.findById(id).<ResponseEntity<?>>map(s -> {
            s.setActivo(!Boolean.TRUE.equals(s.getActivo()));
            servicioRepo.save(s);
            return ResponseEntity.ok(Map.of("mensaje", s.getActivo() ? "Servicio activado." : "Servicio desactivado."));
        }).orElseGet(() -> error(HttpStatus.NOT_FOUND, "El servicio no existe."));
    }

    // DELETE fisico: solo funciona si el servicio no esta usado en reservas/carritos
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        try {
            servicioRepo.deleteById(id);
            return ResponseEntity.ok(Map.of("mensaje", "Servicio eliminado."));
        } catch (DataIntegrityViolationException e) {
            return error(HttpStatus.CONFLICT,
                    "No se puede eliminar: el servicio ya esta usado en reservas. Usa 'Desactivar'.");
        }
    }

    private ResponseEntity<?> error(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", mensaje));
    }
}
