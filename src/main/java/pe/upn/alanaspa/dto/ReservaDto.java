package pe.upn.alanaspa.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.Reserva;

/** Respuesta de una reserva + los records que usa la API (peticion y detalle). */
public record ReservaDto(Integer idReserva, Integer idCliente, String cliente, String telefono,
                         String profesional, LocalDate fechaCita, LocalTime horaInicio, LocalTime horaFin,
                         String origen, String estado, String observaciones, BigDecimal total,
                         List<Linea> servicios) {

    public record Linea(Integer idServicio, String nombre, Integer cantidad,
                        BigDecimal precioUnitario, BigDecimal subtotal) {}

    public record Cambio(String estadoAnterior, String estadoNuevo, LocalDateTime fechaCambio) {}

    public record Detalle(ReservaDto reserva, List<Cambio> historial) {}

    // ---- Peticiones ----
    public record Request(Integer idCliente, ClienteNuevo clienteNuevo, LocalDate fechaCita,
                          LocalTime horaInicio, LocalTime horaFin, String origen, String estado,
                          String observaciones, List<LineaRequest> servicios) {}

    public record ClienteNuevo(String nombres, String apellidos, String telefono, String correo) {}

    public record LineaRequest(Integer idServicio, Integer cantidad, BigDecimal precioUnitario) {}

    public record CambioEstado(String estado) {}

    public static ReservaDto de(Reserva r) {
        List<Linea> lineas = r.getDetalles().stream()
                .map(d -> new Linea(d.getServicio().getIdServicio(), d.getServicio().getNombre(),
                        d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        BigDecimal total = lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        Cliente c = r.getCliente();
        String nombre = (c.getNombres() + " " + (c.getApellidos() == null ? "" : c.getApellidos())).trim();
        String profesional = (r.getProfesional().getNombres() + " " + r.getProfesional().getApellidos()).trim();
        return new ReservaDto(r.getIdReserva(), c.getIdCliente(), nombre, c.getTelefono(), profesional,
                r.getFechaCita(), r.getHoraInicio(), r.getHoraFin(), r.getOrigen(), r.getEstado(),
                r.getObservaciones(), total, lineas);
    }
}
