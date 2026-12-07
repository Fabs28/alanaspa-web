package pe.upn.alanaspa.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/**
 * Tabla clientes. No se mapean id_usuario ni fecha_registro:
 * Hibernate no los toca y MySQL conserva su valor / DEFAULT CURRENT_TIMESTAMP.
 */
@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente")
    private Integer idCliente;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_negocio", nullable = false)
    private Negocio negocio;

    private String nombres;
    private String apellidos;
    private String telefono;
    private String correo;
    private Boolean activo;

    /** No es columna: true si existe una cuenta web (app_usuarios) con el mismo correo. */
    @Transient
    private Boolean conCuenta;

    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }
    public Negocio getNegocio() { return negocio; }
    public void setNegocio(Negocio negocio) { this.negocio = negocio; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public Boolean getConCuenta() { return conCuenta; }
    public void setConCuenta(Boolean conCuenta) { this.conCuenta = conCuenta; }
}
