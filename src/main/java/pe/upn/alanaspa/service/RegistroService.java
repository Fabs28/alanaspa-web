package pe.upn.alanaspa.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.model.Usuario;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.UsuarioRepository;

/**
 * Registro de una clienta desde la web: crea la cuenta (app_usuarios) Y su ficha en la tabla clientes,
 * para que aparezca en "Clientes" del panel. Las dos cosas van en una sola transacción:
 * si una falla, no se guarda ninguna.
 */
@Service
public class RegistroService {

    public record Registro(String nombres, String apellidos, String telefono, String correo, String password) {}

    private final UsuarioRepository usuarioRepo;
    private final ClienteRepository clienteRepo;
    private final NegocioRepository negocioRepo;
    private final PasswordEncoder encoder;

    public RegistroService(UsuarioRepository usuarioRepo, ClienteRepository clienteRepo,
                           NegocioRepository negocioRepo, PasswordEncoder encoder) {
        this.usuarioRepo = usuarioRepo;
        this.clienteRepo = clienteRepo;
        this.negocioRepo = negocioRepo;
        this.encoder = encoder;
    }

    @Transactional
    public void registrar(Registro body) {
        if (body == null) throw error(HttpStatus.BAD_REQUEST, "Completa el formulario.");
        String correo = limpiar(body.correo()) == null ? "" : body.correo().trim().toLowerCase(Locale.ROOT);
        String nombres = limpiar(body.nombres());
        String apellidos = limpiar(body.apellidos());
        String telefono = limpiar(body.telefono());
        String password = body.password();

        // ---- validaciones
        if (nombres == null || nombres.length() > 100) {
            throw error(HttpStatus.BAD_REQUEST, "Ingresa tu nombre.");
        }
        if (apellidos != null && apellidos.length() > 100) {
            throw error(HttpStatus.BAD_REQUEST, "Los apellidos son demasiado largos.");
        }
        if (telefono == null || !telefono.matches("^\\+?[0-9 ]{6,20}$")) {
            throw error(HttpStatus.BAD_REQUEST, "Ingresa un teléfono válido (solo números).");
        }
        if (!correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || correo.length() > 190) {
            throw error(HttpStatus.BAD_REQUEST, "Ingresa un correo válido.");
        }
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña debe tener de 8 a 72 caracteres.");
        }
        if (usuarioRepo.findByCorreoIgnoreCase(correo).isPresent()) {
            throw error(HttpStatus.CONFLICT, "El correo ya está registrado.");
        }

        // ---- ficha en la tabla clientes
        Optional<Cliente> mismoCorreo = clienteRepo.findFirstByCorreoIgnoreCase(correo);
        if (mismoCorreo.isEmpty()) {
            Negocio negocio = negocioRepo.findAll().stream().findFirst()
                    .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "No hay un negocio registrado."));
            // El teléfono es único por negocio. Si ya existe, esa ficha la creó la administradora
            // (o es de otra persona): no se vincula sola para que nadie vea citas ajenas.
            if (clienteRepo.existsByNegocio_IdNegocioAndTelefono(negocio.getIdNegocio(), telefono)) {
                throw error(HttpStatus.CONFLICT, "Ese teléfono ya está registrado en Alana Spa. Escríbenos por "
                        + "WhatsApp para agregar tu correo a tu ficha y luego crea tu cuenta.");
            }
            Cliente c = new Cliente();
            c.setNegocio(negocio);
            c.setNombres(nombres);
            c.setApellidos(apellidos);
            c.setTelefono(telefono);
            c.setCorreo(correo);
            c.setActivo(true);
            clienteRepo.save(c);
        }
        // Si ya había un cliente con ese correo (lo registró la administradora), la cuenta se enlaza
        // con él por el correo y no se duplica la ficha.

        usuarioRepo.save(new Usuario(correo, encoder.encode(password), "CLIENTE"));
    }

    private static String limpiar(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    private static ReservaException error(HttpStatus status, String mensaje) {
        return new ReservaException(status, mensaje);
    }
}
