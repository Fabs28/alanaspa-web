package pe.upn.alanaspa.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.upn.alanaspa.model.HorarioAtencion;

public interface HorarioAtencionRepository extends JpaRepository<HorarioAtencion, Integer> {
    // dia_semana es un ENUM: MySQL lo ordena por su posicion (Lunes ... Domingo)
    List<HorarioAtencion> findByActivoTrueOrderByDiaSemana();
}
