package pe.upn.alanaspa.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.upn.alanaspa.model.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Integer> {

    List<Reserva> findAllByOrderByFechaCitaDescHoraInicioDesc();

    List<Reserva> findByCliente_IdClienteOrderByFechaCitaDescHoraInicioDesc(Integer idCliente);

    // Reservas de la cuenta (se vincula por correo: app_usuarios.correo = clientes.correo)
    List<Reserva> findByCliente_CorreoIgnoreCaseOrderByFechaCitaDescHoraInicioDesc(String correo);

    // Dashboard: reservas de un rango de fechas (una semana)
    List<Reserva> findByFechaCitaBetweenOrderByFechaCitaAscHoraInicioAsc(LocalDate desde, LocalDate hasta);

    // Dashboard: clientes con más reservas (sin canceladas). [idCliente, nombres, apellidos, telefono, total]
    @Query("select r.cliente.idCliente, r.cliente.nombres, r.cliente.apellidos, r.cliente.telefono, count(r) "
         + "from Reserva r where r.estado <> 'cancelada' "
         + "group by r.cliente.idCliente, r.cliente.nombres, r.cliente.apellidos, r.cliente.telefono "
         + "order by count(r) desc")
    List<Object[]> clientesFrecuentes(org.springframework.data.domain.Pageable pagina);

    // Cuenta las reservas NO canceladas que se cruzan con el horario pedido.
    // excluir = id de la reserva que se esta editando (o -1 si es nueva).
    @Query("select count(r) from Reserva r "
         + "where r.profesional.idProfesional = :profesional and r.fechaCita = :fecha "
         + "and r.estado <> 'cancelada' "
         + "and r.horaInicio < :fin and r.horaFin > :inicio "
         + "and r.idReserva <> :excluir")
    long contarSolapadas(@Param("profesional") Integer profesional,
                         @Param("fecha") LocalDate fecha,
                         @Param("inicio") LocalTime inicio,
                         @Param("fin") LocalTime fin,
                         @Param("excluir") Integer excluir);
}
