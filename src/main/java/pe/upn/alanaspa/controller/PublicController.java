package pe.upn.alanaspa.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.model.CategoriaServicio;
import pe.upn.alanaspa.model.HorarioAtencion;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.model.Servicio;
import pe.upn.alanaspa.repository.CategoriaServicioRepository;
import pe.upn.alanaspa.repository.HorarioAtencionRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.ServicioRepository;

/** API pública (visitante): HU01 - HU05. Angular consume estos endpoints. */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final NegocioRepository negocioRepo;
    private final CategoriaServicioRepository categoriaRepo;
    private final ServicioRepository servicioRepo;
    private final HorarioAtencionRepository horarioRepo;

    public PublicController(NegocioRepository negocioRepo, CategoriaServicioRepository categoriaRepo,
                            ServicioRepository servicioRepo, HorarioAtencionRepository horarioRepo) {
        this.negocioRepo = negocioRepo;
        this.categoriaRepo = categoriaRepo;
        this.servicioRepo = servicioRepo;
        this.horarioRepo = horarioRepo;
    }

    // Datos del negocio + whatsapp solo con dígitos (wa.me: +51 982 813 523 -> 51982813523)
    @GetMapping("/negocio")
    public Map<String, Object> negocio() {
        Negocio negocio = negocioRepo.findAll().stream().findFirst().orElse(null);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("negocio", negocio);
        resp.put("whatsapp", negocio != null && negocio.getTelefonoWhatsapp() != null
                ? negocio.getTelefonoWhatsapp().replaceAll("\\D", "") : null);
        return resp;
    }

    // Servicios activos para las tarjetas del inicio
    @GetMapping("/servicios")
    public List<Servicio> servicios() {
        return servicioRepo.findAll().stream()
                .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                .toList();
    }

    // Categorías con sus servicios (la página /servicios)
    @GetMapping("/categorias")
    public List<CategoriaServicio> categorias() {
        return categoriaRepo.findByActivoTrueOrderByIdCategoria();
    }

    // Horarios de atención (HU04): el pie de página los muestra desde la BD
    @GetMapping("/horarios")
    public List<HorarioAtencion> horarios() {
        return horarioRepo.findByActivoTrueOrderByDiaSemana();
    }
}
