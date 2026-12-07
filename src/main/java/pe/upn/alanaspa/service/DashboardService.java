package pe.upn.alanaspa.service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.model.DetalleReserva;
import pe.upn.alanaspa.model.Reserva;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.DetalleReservaRepository;
import pe.upn.alanaspa.repository.ReservaRepository;
import pe.upn.alanaspa.repository.UsuarioRepository;

/**
 * Dashboard del panel (HU15): resumen de una semana (lunes a domingo) + rankings históricos.
 * Las reservas canceladas NO cuentan como reservas ni como servicios pedidos.
 */
@Service
public class DashboardService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    public record Resumen(long reservas, long hoy, long porConfirmar, long completadas, long canceladas,
                          long noAsistio, BigDecimal montoAtendido, BigDecimal montoPorAtender,
                          long clientesActivos, long clientesConCuenta) {}

    public record Dia(LocalDate fecha, long reservas, long completadas, long canceladas) {}

    public record ServicioTop(Integer idServicio, String nombre, long cantidad, BigDecimal monto) {}

    public record ClienteTop(Integer idCliente, String nombre, String telefono, long reservas) {}

    public record Dashboard(LocalDate desde, LocalDate hasta, LocalDate hoyFecha, Resumen resumen, List<Dia> dias,
                            Map<String, Long> estados, Map<String, Long> origenes,
                            List<ServicioTop> serviciosSemana, List<ServicioTop> serviciosHistorico,
                            List<ClienteTop> clientesFrecuentes, List<ReservaDto> proximas) {}

    private final ReservaRepository reservaRepo;
    private final DetalleReservaRepository detalleRepo;
    private final ClienteRepository clienteRepo;
    private final UsuarioRepository usuarioRepo;

    public DashboardService(ReservaRepository reservaRepo, DetalleReservaRepository detalleRepo,
                            ClienteRepository clienteRepo, UsuarioRepository usuarioRepo) {
        this.reservaRepo = reservaRepo;
        this.detalleRepo = detalleRepo;
        this.clienteRepo = clienteRepo;
        this.usuarioRepo = usuarioRepo;
    }

    /** fecha = cualquier día de la semana que se quiere ver (null = semana actual). */
    @Transactional(readOnly = true)
    public Dashboard semana(LocalDate fecha) {
        LocalDate hoy = LocalDate.now(LIMA);
        LocalDateTime ahora = LocalDateTime.now(LIMA);
        LocalDate desde = (fecha == null ? hoy : fecha).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate hasta = desde.plusDays(6);

        List<Reserva> semana = reservaRepo.findByFechaCitaBetweenOrderByFechaCitaAscHoraInicioAsc(desde, hasta);
        List<Reserva> validas = semana.stream().filter(r -> !"cancelada".equals(r.getEstado())).toList();

        // ---- tarjetas de resumen
        long reservasHoy = validas.stream().filter(r -> r.getFechaCita().equals(hoy)).count();
        long porConfirmar = validas.stream().filter(r -> "pendiente".equals(r.getEstado())).count();
        long completadas = contar(semana, "completada");
        long canceladas = contar(semana, "cancelada");
        long noAsistio = contar(semana, "no_asistio");
        BigDecimal atendido = total(validas.stream().filter(r -> "completada".equals(r.getEstado())).toList());
        BigDecimal porAtender = total(validas.stream()
                .filter(r -> "pendiente".equals(r.getEstado()) || "confirmada".equals(r.getEstado())).toList());
        Resumen resumen = new Resumen(validas.size(), reservasHoy, porConfirmar, completadas, canceladas, noAsistio,
                atendido, porAtender, clienteRepo.countByActivoTrue(), usuarioRepo.correosDeClientes().size());

        // ---- reservas por día (lunes a domingo)
        List<Dia> dias = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = desde.plusDays(i);
            List<Reserva> delDia = semana.stream().filter(r -> r.getFechaCita().equals(d)).toList();
            dias.add(new Dia(d, delDia.stream().filter(r -> !"cancelada".equals(r.getEstado())).count(),
                    contar(delDia, "completada"), contar(delDia, "cancelada")));
        }

        // ---- reservas por estado y por origen (la semana completa, con canceladas)
        Map<String, Long> estados = new LinkedHashMap<>();
        for (String e : List.of("pendiente", "confirmada", "completada", "no_asistio", "cancelada")) {
            estados.put(e, contar(semana, e));
        }
        Map<String, Long> origenes = new LinkedHashMap<>();
        for (String o : List.of("whatsapp", "web", "presencial")) {
            origenes.put(o, validas.stream().filter(r -> o.equals(r.getOrigen())).count());
        }

        // ---- servicios más pedidos: en la semana y en toda la historia
        Map<Integer, ServicioTop> acumulado = new LinkedHashMap<>();
        for (Reserva r : validas) {
            for (DetalleReserva d : r.getDetalles()) {
                Integer id = d.getServicio().getIdServicio();
                ServicioTop prev = acumulado.get(id);
                long cant = (prev == null ? 0 : prev.cantidad()) + d.getCantidad();
                BigDecimal monto = (prev == null ? BigDecimal.ZERO : prev.monto()).add(d.getSubtotal());
                acumulado.put(id, new ServicioTop(id, d.getServicio().getNombre(), cant, monto));
            }
        }
        List<ServicioTop> serviciosSemana = acumulado.values().stream()
                .sorted(Comparator.comparingLong(ServicioTop::cantidad).reversed()).limit(6).toList();

        List<ServicioTop> serviciosHistorico = detalleRepo.masPedidosHistorico().stream().limit(6)
                .map(f -> new ServicioTop((Integer) f[0], (String) f[1], ((Number) f[2]).longValue(),
                        f[3] == null ? BigDecimal.ZERO : (BigDecimal) f[3]))
                .toList();

        // ---- clientes que más reservan (histórico)
        List<ClienteTop> frecuentes = reservaRepo.clientesFrecuentes(PageRequest.of(0, 5)).stream()
                .map(f -> new ClienteTop((Integer) f[0],
                        ((String) f[1] + " " + (f[2] == null ? "" : (String) f[2])).trim(),
                        (String) f[3], ((Number) f[4]).longValue()))
                .toList();

        // ---- próximas citas de la semana (pendientes o confirmadas que aún no pasan)
        List<ReservaDto> proximas = validas.stream()
                .filter(r -> "pendiente".equals(r.getEstado()) || "confirmada".equals(r.getEstado()))
                .filter(r -> LocalDateTime.of(r.getFechaCita(), r.getHoraInicio()).isAfter(ahora))
                .limit(8).map(ReservaDto::de).toList();

        return new Dashboard(desde, hasta, hoy, resumen, dias, estados, origenes,
                serviciosSemana, serviciosHistorico, frecuentes, proximas);
    }

    private static long contar(List<Reserva> lista, String estado) {
        return lista.stream().filter(r -> estado.equals(r.getEstado())).count();
    }

    private static BigDecimal total(List<Reserva> lista) {
        return lista.stream().flatMap(r -> r.getDetalles().stream())
                .map(DetalleReserva::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
