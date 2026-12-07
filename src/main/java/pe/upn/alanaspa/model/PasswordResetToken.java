package pe.upn.alanaspa.model;

import java.time.LocalDateTime;
import jakarta.persistence.*;

/** Enlace de recuperación de contraseña. Se guarda solo el HASH del token, nunca el token. */
@Entity @Table(name = "password_reset_tokens")
public class PasswordResetToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "usuario_id", nullable = false) public Long usuarioId;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64) public String tokenHash;
    @Column(name = "expira_en", nullable = false) public LocalDateTime expiraEn;
    @Column(nullable = false) public boolean usado = false;

    public PasswordResetToken() {}
    public PasswordResetToken(Long usuarioId, String tokenHash, LocalDateTime expiraEn) {
        this.usuarioId = usuarioId; this.tokenHash = tokenHash; this.expiraEn = expiraEn;
    }
}
