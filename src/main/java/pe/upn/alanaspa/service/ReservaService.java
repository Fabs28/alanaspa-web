package pe.upn.alanaspa.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.DetalleReserva;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.model.Profesional;
import pe.upn.alanaspa.model.Reserva;
import pe.upn.alanaspa.model.Servicio;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.HistorialReservaRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.ProfesionalRepository;
import pe.upn.alanaspa.repository.ReservaRepository;
import pe.upn.alanaspa.repository.ServicioRepository;

/**
 * Reglas de negocio de las reservas (flujograma To Be):
 * registrar/buscar cliente -> elegir servicios -> guardar en la agenda -> atender -> actualizar estado.
 * El historial de estados lo escribe MySQL con los triggers (historial_reservas).
 */
@Service
public class ReservaService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Set<String> ORIGENES = Set.of("whatsapp", "web", "presencial");
    private static final Set<String> ESTADOS_INICIALES = Set.of("pendiente", "confirmada");
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            "pendiente", Set.of("confirmada", "cancelada", "completada", "no_asistio"),
            "confirmada", Set.of("completada", "cancelada", "no_asistio"));

    private final ReservaRepository reservaRepo;
    private final ClienteRepository clienteRepo;
    private final ServicioRepository servicioRepo;
    private final ProfesionalRepository profesionalRepo;
    private final NegocioRepository negocioRepo;
    private final HistorialReservaRepository historialRepo;

    public ReservaService(ReservaRepository reservaRepo, ClienteRepository clienteRepo,
                          ServicioRepository servicioRepo, ProfesionalRepository profesionalRepo,
                          NegocioRepository negocioRepo, HistorialReservaRepository historialRepo) {
        this.reservaRepo = reservaRepo;
        this.clienteRepo = clienteRepo;
        this.servicioRepo = servicioRepo;
        this.profesionalRepo = profesionalRepo;
        this.negocioRepo = negocioRepo;
        this.historialRepo = historialRepo;
    }

    // ---------------------------------------------------------------- lectura

    @Transactional(readOnly = true)
    public List<ReservaDto> listar(Integer idCliente) {
        List<Reserva> lista = idCliente == null
                ? reservaRepo.findAllByOrderByFechaCitaDescHoraInicioDesc()
                : reservaRepo.findByCliente_IdClienteOrderByFechaCitaDescHoraInicioDesc(idCliente);
        return lista.stream().map(ReservaDto::de).toList();
    }

    @Transactional(readOnly = true)
    public ReservaDto.Detalle detalle(Integer id) {
        Reserva r = buscar(id);
        List<ReservaDto.Cambio> historial = historialRepo.findByIdReservaOrderByIdHistorial(id).stream()
                .map(h -> new ReservaDto.Cambio(h.getEstadoAnterior(), h.getEstadoNuevo(), h.getFechaCambio()))
                .toList();
        return new ReservaDto.Detalle(ReservaDto.de(r), historial);
    }

    @Transactional(readOnly = true)
    public List<ReservaDto> delCliente(String correo) {
        return reservaRepo.findByCliente_CorreoIgnoreCaseOrderByFechaCitaDescHoraInicioDesc(correo).stream()
                .map(ReservaDto::de).toList();
    }

    // ---------------------------------------------------------------- alta / edicion

    /** id == null crea la reserva; si trae id, edita una reserva pendiente o confirmada. */
    @Transactional
    public ReservaDto guardar(Integer id, ReservaDto.Request req) {
        boolean esNueva = id == null;
        Reserva r;
        if (esNueva) {
            r = new Reserva();
        } else {
            r = buscar(id);
            if (!esEditable(r.getEstado())) {
                throw error(HttpStatus.BAD_REQUEST, "Solo se pueden editar reservas pendientes o confirmadas.");
            }
        }

        if (req == null || req.fechaCita() == null || req.horaInicio() == null) {
            throw error(HttpStatus.BAD_REQUEST, "La fecha y la hora de inicio son obligatorias.");
        }
        if (esNueva && req.fechaCita().isBefore(LocalDate.now(LIMA))) {
            throw error(HttpStatus.BAD_REQUEST, "La fecha de la cita no puede ser anterior a hoy.");
        }

        // ---- servicios elegidos
        if (req.servicios() == null || req.servicios().isEmpty()) {
            throw error(HttpStatus.BAD_REQUEST, "Selecciona al menos un servicio.");
        }
        List<DetalleReserva> nuevos = new ArrayList<>();
        Set<Integer> vistos = new HashSet<>();
        int minutos = 0;
        for (ReservaDto.LineaRequest l : req.servicios()) {
            if (l.idServicio() == null) {
                throw error(HttpStatus.BAD_REQUEST, "Hay una fila de servicio sin elegir.");
            }
            if (!vistos.add(l.idServicio())) {
                throw error(HttpStatus.BAD_REQUEST, "Un servicio está repetido: usa la cantidad en lugar de repetirlo.");
            }
            Servicio s = servicioRepo.findById(l.idServicio())
                    .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "Uno de los servicios no existe."));
            if (esNueva && !Boolean.TRUE.equals(s.getActivo())) {
                throw error(HttpStatus.BAD_REQUEST, "El servicio '" + s.getNombre() + "' está inactivo.");
            }
            int cantidad = l.cantidad() == null ? 1 : l.cantidad();
            if (cantidad < 1) {
                throw error(HttpStatus.BAD_REQUEST, "La cantidad debe ser al menos 1.");
            }
            BigDecimal precio = l.precioUnitario() != null ? l.precioUnitario()
                    : (s.getPrecio() != null ? s.getPrecio() : s.getPrecioDesde());
            if (precio == null || precio.signum() < 0) {
                throw error(HttpStatus.BAD_REQUEST, "Indica un precio válido para '" + s.getNombre() + "'.");
            }
            precio = precio.setScale(2, RoundingMode.HALF_UP);   // la BD exige subtotal = cantidad * precio
            minutos += (s.getDuracionMinutos() == null ? 60 : s.getDuracionMinutos()) * cantidad;

            DetalleReserva d = new DetalleReserva();
            d.setServicio(s);
            d.setCantidad(cantidad);
            d.setPrecioUnitario(precio);
            d.setSubtotal(precio.multiply(BigDecimal.valueOf(cantidad)));
            nuevos.add(d);
        }

        // ---- horario (si no se manda hora de fin, se calcula con la duracion de los servicios)
        LocalTime inicio = req.horaInicio();
        LocalTime fin = req.horaFin() != null ? req.horaFin() : inicio.plusMinutes(minutos);
        if (!fin.isAfter(inicio)) {
            throw error(HttpStatus.BAD_REQUEST,
                    "La hora de fin debe ser posterior a la de inicio (la cita debe terminar el mismo día).");
        }

        // ---- profesional (una sola: la administradora)
        Profesional profesional = esNueva
                ? profesionalRepo.findFirstByActivoTrueOrderByIdProfesional()
                        .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "No hay una profesional activa registrada."))
                : r.getProfesional();

        long choques = reservaRepo.contarSolapadas(profesional.getIdProfesional(), req.fechaCita(),
                inicio, fin, esNueva ? -1 : id);
        if (choques > 0) {
            throw error(HttpStatus.CONFLICT, "Ya hay otra reserva en ese horario. Elige otra hora.");
        }

        // ---- origen
        String origen = vacio(req.origen()) ? "whatsapp" : req.origen().trim().toLowerCase();
        if (!ORIGENES.contains(origen)) {
            throw error(HttpStatus.BAD_REQUEST, "El origen de la reserva no es válido.");
        }

        try {
            if (esNueva) {
                String estado = vacio(req.estado()) ? "confirmada" : req.estado().trim().toLowerCase();
                if (!ESTADOS_INICIALES.contains(estado)) {
                    throw error(HttpStatus.BAD_REQUEST, "Una reserva nueva solo puede quedar pendiente o confirmada.");
                }
                r.setCliente(resolverCliente(req));   // se hace al final: si algo falla antes, no se crea el cliente
                r.setProfesional(profesional);
                r.setEstado(estado);
            } else {
                // borrar el detalle anterior ANTES de insertar el nuevo (uq_reserva_servicio)
                r.getDetalles().clear();
                reservaRepo.saveAndFlush(r);
            }
            r.setFechaCita(req.fechaCita());
            r.setHoraInicio(inicio);
            r.setHoraFin(fin);
            r.setOrigen(origen);
            r.setObservaciones(vacio(req.observaciones()) ? null : req.observaciones().trim());
            for (DetalleReserva d : nuevos) {
                d.setReserva(r);
                r.getDetalles().add(d);
            }
            reservaRepo.saveAndFlush(r);
        } catch (DataIntegrityViolationException e) {
            throw error(HttpStatus.CONFLICT, "No se pudo guardar: ya existe una reserva (quizá cancelada) con esa "
                    + "misma hora de inicio. Ejecuta migracion_reservas.sql en MySQL.");
        }
        return ReservaDto.de(r);
    }

    // ---------------------------------------------------------------- estados

    @Transactional
    public ReservaDto cambiarEstado(Integer id, String nuevo) {
        Reserva r = buscar(id);
        String actual = r.getEstado();
        Set<String> permitidos = TRANSICIONES.getOrDefault(actual, Set.of());
        if (nuevo == null || !permitidos.contains(nuevo)) {
            throw error(HttpStatus.BAD_REQUEST, "No se puede pasar una reserva de '"
                    + actual.replace('_', ' ') + "' a '" + (nuevo == null ? "" : nuevo.replace('_', ' ')) + "'.");
        }
        if (("completada".equals(nuevo) || "no_asistio".equals(nuevo))
                && r.getFechaCita().isAfter(LocalDate.now(LIMA))) {
            throw error(HttpStatus.BAD_REQUEST, "La cita aún no ocurre: solo puedes cancelarla.");
        }
        r.setEstado(nuevo);
        reservaRepo.saveAndFlush(r);   // el trigger guarda el cambio en historial_reservas
        return ReservaDto.de(r);
    }

    /** La clienta cancela su propia cita (HU08). Se verifica que la reserva sea de su correo. */
    @Transactional
    public ReservaDto cancelarDelCliente(Integer id, String correo) {
        Reserva r = reservaRepo.findById(id).orElse(null);
        String correoCliente = r == null ? null : r.getCliente().getCorreo();
        if (r == null || correoCliente == null || !correoCliente.equalsIgnoreCase(correo)) {
            throw error(HttpStatus.NOT_FOUND, "La reserva no existe.");
        }
        if (!esEditable(r.getEstado())) {
            throw error(HttpStatus.BAD_REQUEST, "Esta reserva ya no se puede cancelar.");
        }
        if (!LocalDateTime.of(r.getFechaCita(), r.getHoraInicio()).isAfter(LocalDateTime.now(LIMA))) {
            throw error(HttpStatus.BAD_REQUEST, "La cita ya pasó, no se puede cancelar.");
        }
        r.setEstado("cancelada");
        reservaRepo.saveAndFlush(r);
        return ReservaDto.de(r);
    }

    // ---------------------------------------------------------------- auxiliares

    private Cliente resolverCliente(ReservaDto.Request req) {
        if (req.idCliente() != null) {
            Cliente c = clienteRepo.findById(req.idCliente())
                    .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "El cliente no existe."));
            if (!Boolean.TRUE.equals(c.getActivo())) {
                throw error(HttpStatus.BAD_REQUEST, "El cliente está inactivo.");
            }
            return c;
        }
        ReservaDto.ClienteNuevo n = req.clienteNuevo();
        if (n == null) {
            throw error(HttpStatus.BAD_REQUEST, "Selecciona un cliente o registra uno nuevo.");
        }
        if (vacio(n.nombres())) throw error(HttpStatus.BAD_REQUEST, "El nombre del cliente es obligatorio.");
        if (vacio(n.telefono())) throw error(HttpStatus.BAD_REQUEST, "El teléfono del cliente es obligatorio.");
        Negocio negocio = negocioRepo.findAll().stream().findFirst()
                .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "No hay un negocio registrado."));
        String telefono = n.telefono().trim();
        if (clienteRepo.existsByNegocio_IdNegocioAndTelefono(negocio.getIdNegocio(), telefono)) {
            throw error(HttpStatus.CONFLICT, "Ya existe un cliente con ese teléfono: búscalo en la lista.");
        }
        Cliente c = new Cliente();
        c.setNegocio(negocio);
        c.setNombres(n.nombres().trim());
        c.setApellidos(vacio(n.apellidos()) ? null : n.apellidos().trim());
        c.setTelefono(telefono);
        c.setCorreo(vacio(n.correo()) ? null : n.correo().trim());
        c.setActivo(true);
        return clienteRepo.save(c);
    }

    private Reserva buscar(Integer id) {
        return reservaRepo.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "La reserva no existe."));
    }

    private static boolean esEditable(String estado) {
        return "pendiente".equals(estado) || "confirmada".equals(estado);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static ReservaException error(HttpStatus status, String mensaje) {
        return new ReservaException(status, mensaje);
    }
}
