package pe.upn.alanaspa.model;

import jakarta.persistence.*;
import java.time.LocalTime;

/** Tabla horarios_atencion (solo lectura: se muestra en el pie de la web publica). */
@Entity
@Table(name = "horarios_atencion")
public class HorarioAtencion {

    @Id
    @Column(name = "id_horario")
    private Integer idHorario;

    @Column(name = "dia_semana")
    private String diaSemana;

    @Column(name = "hora_inicio")
    private LocalTime horaInicio;

    @Column(name = "hora_fin")
    private LocalTime horaFin;

    @Column(name = "descanso_inicio")
    private LocalTime descansoInicio;

    @Column(name = "descanso_fin")
    private LocalTime descansoFin;

    private Boolean activo;

    public Integer getIdHorario() { return idHorario; }
    public void setIdHorario(Integer idHorario) { this.idHorario = idHorario; }
    public String getDiaSemana() { return diaSemana; }
    public void setDiaSemana(String diaSemana) { this.diaSemana = diaSemana; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public LocalTime getDescansoInicio() { return descansoInicio; }
    public void setDescansoInicio(LocalTime descansoInicio) { this.descansoInicio = descansoInicio; }
    public LocalTime getDescansoFin() { return descansoFin; }
    public void setDescansoFin(LocalTime descansoFin) { this.descansoFin = descansoFin; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
