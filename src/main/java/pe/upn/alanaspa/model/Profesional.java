package pe.upn.alanaspa.model;

import jakarta.persistence.*;

/** Tabla profesionales (solo lectura: hoy existe una sola profesional, Ana Puma). */
@Entity
@Table(name = "profesionales")
public class Profesional {

    @Id
    @Column(name = "id_profesional")
    private Integer idProfesional;

    private String nombres;
    private String apellidos;
    private Boolean activo;

    public Integer getIdProfesional() { return idProfesional; }
    public void setIdProfesional(Integer idProfesional) { this.idProfesional = idProfesional; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
