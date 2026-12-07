package pe.upn.alanaspa.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.upn.alanaspa.model.Profesional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Integer> {
    Optional<Profesional> findFirstByActivoTrueOrderByIdProfesional();
}
