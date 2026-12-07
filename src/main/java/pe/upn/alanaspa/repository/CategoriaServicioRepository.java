package pe.upn.alanaspa.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.upn.alanaspa.model.CategoriaServicio;

public interface CategoriaServicioRepository extends JpaRepository<CategoriaServicio, Integer> {
    List<CategoriaServicio> findByActivoTrueOrderByIdCategoria();
}
