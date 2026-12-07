package pe.upn.alanaspa.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.upn.alanaspa.model.DetalleReserva;

public interface DetalleReservaRepository extends JpaRepository<DetalleReserva, Integer> {

    /** Servicios más pedidos en toda la historia (sin contar reservas canceladas). [id, nombre, cantidad, monto] */
    @Query("select d.servicio.idServicio, d.servicio.nombre, sum(d.cantidad), sum(d.subtotal) "
         + "from DetalleReserva d where d.reserva.estado <> 'cancelada' "
         + "group by d.servicio.idServicio, d.servicio.nombre order by sum(d.cantidad) desc")
    List<Object[]> masPedidosHistorico();
}
