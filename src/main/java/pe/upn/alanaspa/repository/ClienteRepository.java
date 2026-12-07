package pe.upn.alanaspa.repository;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.alanaspa.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    // El telefono es unico por negocio (uq_cliente_tel)
    boolean existsByNegocio_IdNegocioAndTelefono(Integer idNegocio, String telefono);

    // Vincula la cuenta web con el cliente (mismo correo)
    Optional<Cliente> findFirstByCorreoIgnoreCase(String correo);

    // Webhook de WhatsApp: busca al cliente por el telefono con el que escribio (en varios formatos)
    Optional<Cliente> findFirstByNegocio_IdNegocioAndTelefonoIn(Integer idNegocio, Collection<String> telefonos);

    long countByActivoTrue();

    boolean existsByNegocio_IdNegocioAndTelefonoAndIdClienteNot(Integer idNegocio, String telefono, Integer idCliente);
}
