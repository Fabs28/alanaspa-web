package pe.upn.alanaspa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upn.alanaspa.model.Negocio;

public interface NegocioRepository extends JpaRepository<Negocio, Integer> {
}
