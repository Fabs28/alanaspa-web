package pe.upn.alanaspa.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.model.Servicio;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.ServicioRepository;

/**
 * Asistente de reservas por WhatsApp: conversa con la clienta por mensajes de texto, paso a paso.
 *
 *   hola -> nombre -> apellidos -> correo -> servicio(s) -> fecha -> hora -> resumen -> "SI"
 *
 * Si el telefono ya es de un cliente registrado, se saltan los datos personales.
 * La reserva se guarda con ReservaService.guardar (pendiente, origen "whatsapp"), asi se aplican las
 * mismas reglas que en el panel (sin cruces de horario, servicio activo...).
 * El estado de cada conversacion vive en memoria (se pierde si se reinicia el backend) y caduca a los 30 minutos.
 */
@Service
public class BotReservaService {

    private static final Logger log = LoggerFactory.getLogger(BotReservaService.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Duration CADUCA = Duration.ofMinutes(30);
    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FECHA_BONITA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES_PE);

    private enum Paso { NOMBRES, APELLIDOS, CORREO, SERVICIO, FECHA, HORA, CONFIRMAR }

    private static final class Conversacion {
        Paso paso;
        Integer idCliente;          // si el telefono ya es de un cliente
        String nombreCliente;       // para saludar
        String nombres, apellidos, correo;
        List<Servicio> servicios = new ArrayList<>();
        LocalDate fecha;
        LocalTime hora;
        Instant ultimo = Instant.now();
    }

    private final Map<String, Conversacion> conversaciones = new ConcurrentHashMap<>();

    private final ReservaService reservaService;
    private final ClienteRepository clienteRepo;
    private final NegocioRepository negocioRepo;
    private final ServicioRepository servicioRepo;

    public BotReservaService(ReservaService reservaService, ClienteRepository clienteRepo,
                             NegocioRepository negocioRepo, ServicioRepository servicioRepo) {
        this.reservaService = reservaService;
        this.clienteRepo = clienteRepo;
        this.negocioRepo = negocioRepo;
        this.servicioRepo = servicioRepo;
    }

    /**
     * @param telefono teléfono ya normalizado (9 dígitos)
     * @param texto    lo que escribió la clienta
     * @return el mensaje con el que hay que responderle
     */
    public synchronized String responder(String telefono, String texto) {
        limpiarCaducadas();
        Conversacion c = conversaciones.get(telefono);

        if (c != null && BotParser.esCancelar(texto)) {
            conversaciones.remove(telefono);
            return "Listo, cancelé tu solicitud. Cuando quieras reservar, escribe *hola* 💆‍♀️";
        }
        if (c != null && BotParser.esReiniciar(texto)) {
            conversaciones.remove(telefono);
            c = null;
            return iniciar(telefono);
        }
        if (c == null) {
            if (BotParser.esInicio(texto)) return iniciar(telefono);
            return "Hola 👋 Soy el asistente de Alana Spa. Escribe *reservar* y te ayudo a agendar tu cita.";
        }

        c.ultimo = Instant.now();
        return switch (c.paso) {
            case NOMBRES -> pasoNombres(c, texto);
            case APELLIDOS -> pasoApellidos(c, texto);
            case CORREO -> pasoCorreo(c, texto);
            case SERVICIO -> pasoServicio(c, texto);
            case FECHA -> pasoFecha(c, texto);
            case HORA -> pasoHora(c, texto);
            case CONFIRMAR -> pasoConfirmar(telefono, c, texto);
        };
    }

    // ---------------------------------------------------------------- inicio

    private String iniciar(String telefono) {
        Conversacion c = new Conversacion();
        conversaciones.put(telefono, c);
        Optional<Cliente> existente = buscarCliente(telefono);
        if (existente.isPresent()) {
            Cliente cli = existente.get();
            c.idCliente = cli.getIdCliente();
            c.nombreCliente = cli.getNombres();
            c.paso = Paso.SERVICIO;
            return "¡Hola, " + cli.getNombres() + "! 👋 Qué gusto saludarte de nuevo. "
                    + "(Escribe *cancelar* en cualquier momento.)\n\n" + menuServicios();
        }
        c.paso = Paso.NOMBRES;
        return "¡Hola! 👋 Soy el asistente de Alana Spa. Te ayudo a reservar tu cita en unos pasos. "
                + "(Escribe *cancelar* en cualquier momento.)\n\nPrimero, ¿cuál es tu *nombre*?";
    }

    // ---------------------------------------------------------------- pasos

    private String pasoNombres(Conversacion c, String texto) {
        Optional<String> n = BotParser.nombre(texto);
        if (n.isEmpty()) return "No pude leer tu nombre 🙈 Escríbelo solo con letras, por favor.";
        c.nombres = n.get();
        c.paso = Paso.APELLIDOS;
        return "Gracias, " + c.nombres + ". ¿Y tus *apellidos*?";
    }

    private String pasoApellidos(Conversacion c, String texto) {
        Optional<String> n = BotParser.nombre(texto);
        if (n.isEmpty()) return "No pude leer tus apellidos 🙈 Escríbelos solo con letras, por favor.";
        c.apellidos = n.get();
        c.paso = Paso.CORREO;
        return "¿Cuál es tu *correo electrónico*? (Si no tienes, escribe *no*)";
    }

    private String pasoCorreo(Conversacion c, String texto) {
        if (BotParser.esNo(texto)) {
            c.correo = null;
        } else {
            Optional<String> m = BotParser.correo(texto);
            if (m.isEmpty()) return "Ese correo no parece válido 🤔 Revisa que tenga @ y un dominio, o escribe *no*.";
            c.correo = m.get();
        }
        c.paso = Paso.SERVICIO;
        return menuServicios();
    }

    private String pasoServicio(Conversacion c, String texto) {
        if (BotParser.esLista(texto)) return menuServicios();
        List<Integer> pedidos = BotParser.numeros(texto);
        if (pedidos.isEmpty()) {
            return "Responde con el *número* del servicio (por ejemplo *1*), o escribe *lista* para verlos otra vez.";
        }
        Map<Integer, Servicio> activos = serviciosActivos();
        List<Servicio> elegidos = new ArrayList<>();
        List<Integer> invalidos = new ArrayList<>();
        for (Integer id : pedidos) {
            Servicio s = activos.get(id);
            if (s == null) invalidos.add(id); else elegidos.add(s);
        }
        if (!invalidos.isEmpty()) {
            return "No encontré el servicio " + invalidos.toString().replaceAll("[\\[\\]]", "")
                    + " 🤔 Elige solo números de la lista, o escribe *lista* para verla otra vez.";
        }
        c.servicios = elegidos;
        c.paso = Paso.FECHA;
        return "Perfecto 💕 " + nombresServicios(elegidos) + ".\n\n¿Para qué *fecha* quieres tu cita? "
                + "(por ejemplo: *20/12*, *mañana*)";
    }

    private String pasoFecha(Conversacion c, String texto) {
        LocalDate hoy = LocalDate.now(LIMA);
        Optional<LocalDate> f = BotParser.fecha(texto, hoy);
        if (f.isEmpty()) return "No entendí la fecha 🤔 Escríbela así: *20/12*, *20/12/2026* o *mañana*.";
        if (f.get().isBefore(hoy)) return "Esa fecha ya pasó 😅 Dime una fecha desde hoy.";
        if (f.get().isAfter(hoy.plusYears(1))) return "Esa fecha está muy lejos 😅 Dime una fecha dentro del próximo año.";
        c.fecha = f.get();
        c.paso = Paso.HORA;
        return "Anotado: " + FECHA_BONITA.format(c.fecha) + " 📅\n¿A qué *hora*? (por ejemplo: *16:00* o *4pm*)";
    }

    private String pasoHora(Conversacion c, String texto) {
        Optional<LocalTime> h = BotParser.hora(texto);
        if (h.isEmpty()) return "No entendí la hora 🤔 Escríbela así: *16:00*, *4pm* o *10am*.";
        if (LocalDateTime.of(c.fecha, h.get()).isBefore(LocalDateTime.now(LIMA))) {
            return "Esa hora ya pasó 😅 Dime una hora posterior a la actual.";
        }
        c.hora = h.get();
        c.paso = Paso.CONFIRMAR;
        return resumen(c);
    }

    private String pasoConfirmar(String telefono, Conversacion c, String texto) {
        if (BotParser.esNo(texto)) {
            c.paso = Paso.FECHA;
            return "Sin problema. Dime de nuevo la *fecha* 📅 (por ejemplo: *20/12*, *mañana*)";
        }
        if (!BotParser.esSi(texto)) {
            return "Responde *SI* para confirmar, *NO* para cambiar la fecha y la hora, o *cancelar*.";
        }
        try {
            ReservaDto r = reservaService.guardar(null, pedido(telefono, c));
            conversaciones.remove(telefono);
            return "✅ ¡Listo, " + primerNombre(r.cliente()) + "! Tu reserva *#" + r.idReserva() + "* quedó registrada: "
                    + nombresServicios(c.servicios) + ", " + FECHA_BONITA.format(r.fechaCita()) + " a las "
                    + r.horaInicio() + ".\n\nEstá *pendiente de confirmación*: te escribiremos para confirmarla "
                    + "y coordinar el pago por Yape 💜";
        } catch (ReservaException e) {
            if (e.getStatus() == HttpStatus.CONFLICT) {
                // horario ocupado: se conservan los servicios y se pide otra fecha/hora
                c.paso = Paso.FECHA;
                return e.getMessage() + "\nDime la *fecha* que prefieres (puede ser la misma) y luego la hora.";
            }
            conversaciones.remove(telefono);
            return "No pude registrar tu reserva: " + e.getMessage() + "\nEscribe *hola* para intentarlo de nuevo.";
        } catch (Exception e) {
            log.error("[Bot] Error guardando la reserva", e);
            conversaciones.remove(telefono);
            return "Tuvimos un problema al guardar tu reserva 😔 Escribe *hola* para intentarlo de nuevo.";
        }
    }

    // ---------------------------------------------------------------- mensajes y datos

    private String menuServicios() {
        StringBuilder sb = new StringBuilder("¿Qué servicio deseas? Responde con el *número* "
                + "(puedes elegir varios separados por coma, ej.: *1, 27*):\n");
        for (Servicio s : serviciosActivos().values()) {
            sb.append('\n').append(s.getIdServicio()).append(". ").append(s.getNombre());
            String p = precioTexto(s);
            if (!p.isEmpty()) sb.append(" - ").append(p);
        }
        return sb.toString();
    }

    private String resumen(Conversacion c) {
        String quien = c.nombreCliente != null ? c.nombreCliente : c.nombres + " " + c.apellidos;
        StringBuilder sb = new StringBuilder("Revisa tu reserva 📝\n\n");
        sb.append("👤 ").append(quien).append('\n');
        for (Servicio s : c.servicios) sb.append("💆 ").append(s.getNombre()).append('\n');
        sb.append("📅 ").append(FECHA_BONITA.format(c.fecha)).append('\n');
        sb.append("🕓 ").append(c.hora).append('\n');
        String total = totalTexto(c.servicios);
        if (!total.isEmpty()) sb.append("💰 ").append(total).append('\n');
        sb.append("\nResponde *SI* para confirmar, *NO* para cambiar la fecha y la hora, o *cancelar*.");
        return sb.toString();
    }

    private ReservaDto.Request pedido(String telefono, Conversacion c) {
        ReservaDto.ClienteNuevo nuevo = c.idCliente != null ? null
                : new ReservaDto.ClienteNuevo(c.nombres, c.apellidos, telefono, c.correo);
        List<ReservaDto.LineaRequest> lineas = c.servicios.stream()
                .map(s -> new ReservaDto.LineaRequest(s.getIdServicio(), 1, null)).toList();
        return new ReservaDto.Request(c.idCliente, nuevo, c.fecha, c.hora, null, "whatsapp", "pendiente",
                "Reserva recibida por WhatsApp (asistente).", lineas);
    }

    private Optional<Cliente> buscarCliente(String telefono) {
        Optional<Negocio> negocio = negocioRepo.findAll().stream().findFirst();
        if (negocio.isEmpty()) return Optional.empty();
        return clienteRepo.findFirstByNegocio_IdNegocioAndTelefonoIn(negocio.get().getIdNegocio(),
                TelefonoPe.variantes(telefono));
    }

    /** Servicios activos ordenados por id (el numero que ve la clienta es el id del servicio). */
    private Map<Integer, Servicio> serviciosActivos() {
        Map<Integer, Servicio> r = new java.util.LinkedHashMap<>();
        servicioRepo.findAll().stream()
                .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                .sorted(Comparator.comparing(Servicio::getIdServicio))
                .forEach(s -> r.put(s.getIdServicio(), s));
        return r;
    }

    private static String precioTexto(Servicio s) {
        if (s.getPrecio() != null) return "S/ " + limpio(s.getPrecio());
        if (s.getPrecioDesde() != null && s.getPrecioHasta() != null) {
            return "S/ " + limpio(s.getPrecioDesde()) + " - " + limpio(s.getPrecioHasta());
        }
        if (s.getPrecioDesde() != null) return "desde S/ " + limpio(s.getPrecioDesde());
        return "";
    }

    /** Suma de los precios; si algun servicio tiene precio variable se indica "desde". */
    private static String totalTexto(List<Servicio> servicios) {
        BigDecimal total = BigDecimal.ZERO;
        boolean variable = false;
        boolean alguno = false;
        for (Servicio s : servicios) {
            if (s.getPrecio() != null) {
                total = total.add(s.getPrecio());
                alguno = true;
            } else if (s.getPrecioDesde() != null) {
                total = total.add(s.getPrecioDesde());
                variable = true;
                alguno = true;
            }
        }
        if (!alguno) return "";
        return (variable ? "Total desde S/ " : "Total S/ ") + limpio(total);
    }

    private static String limpio(BigDecimal n) {
        return n.stripTrailingZeros().scale() <= 0 ? n.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString()
                : n.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String nombresServicios(List<Servicio> servicios) {
        return String.join(", ", servicios.stream().map(Servicio::getNombre).toList());
    }

    private static String primerNombre(String completo) {
        int i = completo.indexOf(' ');
        return i < 0 ? completo : completo.substring(0, i);
    }

    private void limpiarCaducadas() {
        Instant limite = Instant.now().minus(CADUCA);
        conversaciones.values().removeIf(c -> c.ultimo.isBefore(limite));
    }
}
