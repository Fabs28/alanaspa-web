package pe.upn.alanaspa.model;
import jakarta.persistence.*;
@Entity @Table(name="app_usuarios")
public class Usuario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true,length=190) public String correo;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String rol;
 @Column(nullable=false) public boolean activo=true;
 public Usuario() {}
 public Usuario(String correo,String passwordHash,String rol){this.correo=correo;this.passwordHash=passwordHash;this.rol=rol;}
}
