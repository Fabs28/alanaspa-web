package pe.upn.alanaspa.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.alanaspa.model.PasswordResetToken;
import pe.upn.alanaspa.model.Usuario;
import pe.upn.alanaspa.repository.PasswordResetTokenRepository;
import pe.upn.alanaspa.repository.UsuarioRepository;

/**
 * Recuperación de contraseña por correo.
 * 1) solicitar(): crea un token aleatorio de un solo uso (vale 30 min), guarda su hash y envía el enlace.
 * 2) restablecer(): si el token es válido, cambia la contraseña y lo marca como usado.
 */
@Service
public class RecuperacionService {
    private static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final Logger log = LoggerFactory.getLogger(RecuperacionService.class);
    private static final String ENLACE_INVALIDO = "El enlace no es válido o ya venció. Solicita uno nuevo.";

    private final UsuarioRepository usuarios;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final JavaMailSender mail;

    @Value("${alana.frontend-url}") private String frontendUrl;
    @Value("${spring.mail.username:}") private String remitente;

    public RecuperacionService(UsuarioRepository usuarios, PasswordResetTokenRepository tokens,
                               PasswordEncoder encoder, JavaMailSender mail) {
        this.usuarios = usuarios; this.tokens = tokens; this.encoder = encoder; this.mail = mail;
    }

    @Transactional
    public void solicitar(String correo) {
        String c = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> u = usuarios.findByCorreoIgnoreCase(c).filter(x -> x.activo);
        if (u.isEmpty()) return;   // no revelamos si el correo existe: la respuesta al usuario es siempre la misma

        tokens.invalidarPendientes(u.get().id);
        String token = nuevoToken();
        tokens.save(new PasswordResetToken(u.get().id, sha256(token), LocalDateTime.now().plus(VIGENCIA)));
        enviar(c, frontendUrl + "/restablecer?token=" + token);
    }

    @Transactional
    public void restablecer(String token, String nueva) {
        if (nueva == null || nueva.length() < 8 || nueva.length() > 72)
            throw new ReservaException(HttpStatus.BAD_REQUEST, "La contraseña debe tener de 8 a 72 caracteres.");

        PasswordResetToken t = tokens.findByTokenHash(sha256(token == null ? "" : token))
                .filter(x -> !x.usado && x.expiraEn.isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ReservaException(HttpStatus.BAD_REQUEST, ENLACE_INVALIDO));
        Usuario u = usuarios.findById(t.usuarioId)
                .orElseThrow(() -> new ReservaException(HttpStatus.BAD_REQUEST, ENLACE_INVALIDO));

        u.passwordHash = encoder.encode(nueva);
        t.usado = true;   // un solo uso
    }

    private void enviar(String para, String enlace) {
        if (remitente.isBlank()) {   // sin SMTP configurado: solo se escribe en la consola
            log.info("[Recuperación] Sin MAIL_USER configurado. Enlace para {}: {}", para, enlace);
            return;
        }
        try {
            var m = new SimpleMailMessage();
            m.setFrom(remitente);
            m.setTo(para);
            m.setSubject("Restablece tu contraseña - Alana Spa");
            m.setText("Hola,\n\nRecibimos una solicitud para restablecer tu contraseña en Alana Spa. "
                    + "Usa este enlace (vale 30 minutos y solo se puede usar una vez):\n\n" + enlace
                    + "\n\nSi no fuiste tú, ignora este correo: tu contraseña no cambiará.\n\nAlana Spa");
            mail.send(m);
        } catch (MailException e) {
            log.error("No se pudo enviar el correo de recuperación", e);
        }
    }

    private static String nuevoToken() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
