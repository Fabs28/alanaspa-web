package pe.upn.alanaspa.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.upn.alanaspa.model.HistorialReserva;

public interface HistorialReservaRepository extends JpaRepository<HistorialReserva, Integer> {
    List<HistorialReserva> findByIdReservaOrderByIdHistorial(Integer idReserva);
}
