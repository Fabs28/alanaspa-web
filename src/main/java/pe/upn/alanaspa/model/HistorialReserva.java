package pe.upn.alanaspa.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Tabla historial_reservas (solo lectura: la llenan los triggers de MySQL). */
@Entity
@Table(name = "historial_reservas")
public class HistorialReserva {

    @Id
    @Column(name = "id_historial")
    private Integer idHistorial;

    @Column(name = "id_reserva")
    private Integer idReserva;

    @Column(name = "estado_anterior")
    private String estadoAnterior;

    @Column(name = "estado_nuevo")
    private String estadoNuevo;

    @Column(name = "fecha_cambio")
    private LocalDateTime fechaCambio;

    public Integer getIdHistorial() { return idHistorial; }
    public Integer getIdReserva() { return idReserva; }
    public String getEstadoAnterior() { return estadoAnterior; }
    public String getEstadoNuevo() { return estadoNuevo; }
    public LocalDateTime getFechaCambio() { return fechaCambio; }
}
