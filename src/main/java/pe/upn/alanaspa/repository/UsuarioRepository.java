package pe.upn.alanaspa.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.upn.alanaspa.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    // Correos de las cuentas de clientas (para marcar "con cuenta web" en la lista de clientes)
    @Query("select lower(u.correo) from Usuario u where u.rol = 'CLIENTE'")
    List<String> correosDeClientes();
}
