package pe.upn.alanaspa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import pe.upn.alanaspa.dto.ReservaDto;
import pe.upn.alanaspa.model.Cliente;
import pe.upn.alanaspa.model.Negocio;
import pe.upn.alanaspa.model.Servicio;
import pe.upn.alanaspa.repository.ClienteRepository;
import pe.upn.alanaspa.repository.NegocioRepository;
import pe.upn.alanaspa.repository.ServicioRepository;
import pe.upn.alanaspa.service.BotReservaService;
import pe.upn.alanaspa.service.ReservaException;
import pe.upn.alanaspa.service.ReservaService;

/** Conversacion del asistente de reservas, paso a paso (con repositorios simulados). */
class BotReservaServiceTest {

    static final String TEL = "912345678";
    static final String FECHA = LocalDate.now(ZoneId.of("America/Lima")).plusDays(10)
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

    ReservaService reservaService = mock(ReservaService.class);
    ClienteRepository clienteRepo = mock(ClienteRepository.class);
    NegocioRepository negocioRepo = mock(NegocioRepository.class);
    ServicioRepository servicioRepo = mock(ServicioRepository.class);
    BotReservaService bot;

    static Servicio servicio(int id, String nombre, BigDecimal precio, BigDecimal desde, boolean activo) {
        Servicio s = new Servicio();
        s.setIdServicio(id);
        s.setNombre(nombre);
        s.setPrecio(precio);
        s.setPrecioDesde(desde);
        s.setActivo(activo);
        return s;
    }

    static ReservaDto reservaDto() {
        return new ReservaDto(7, 1, "María Pérez", TEL, "Alana", LocalDate.now().plusDays(10),
                LocalTime.of(16, 0), LocalTime.of(17, 0), "whatsapp", "pendiente", null, new BigDecimal("60"),
                List.of(new ReservaDto.Linea(1, "Simple - Papada y/o mejillas", 1, new BigDecimal("60"), new BigDecimal("60"))));
    }

    @BeforeEach
    void preparar() {
        Negocio n = new Negocio();
        n.setIdNegocio(1);
        when(negocioRepo.findAll()).thenReturn(List.of(n));
        when(clienteRepo.findFirstByNegocio_IdNegocioAndTelefonoIn(eq(1), anyCollection())).thenReturn(Optional.empty());
        when(servicioRepo.findAll()).thenReturn(List.of(
                servicio(27, "Adicional Peptona Villar", null, new BigDecimal("30"), true),
                servicio(1, "Simple - Papada y/o mejillas", new BigDecimal("60.00"), null, true),
                servicio(2, "Servicio apagado", new BigDecimal("10"), null, false)));
        bot = new BotReservaService(reservaService, clienteRepo, negocioRepo, servicioRepo);
    }

    /** Lleva a una clienta nueva hasta el resumen (justo antes de confirmar). */
    String hastaElResumen(String servicios) {
        bot.responder(TEL, "hola");
        bot.responder(TEL, "maría");
        bot.responder(TEL, "pérez");
        bot.responder(TEL, "maria@mail.com");
        bot.responder(TEL, servicios);
        bot.responder(TEL, FECHA);
        return bot.responder(TEL, "4pm");
    }

    // ---- camino feliz
    @Test
    void clienteNuevoReservaDePrincipioAFin() {
        when(reservaService.guardar(any(), any())).thenReturn(reservaDto());

        assertTrue(bot.responder(TEL, "Hola").contains("nombre"));
        assertTrue(bot.responder(TEL, "maría").contains("apellidos"));
        assertTrue(bot.responder(TEL, "pérez").contains("correo"));
        String menu = bot.responder(TEL, "maria@mail.com");
        assertTrue(menu.contains("1. Simple - Papada y/o mejillas - S/ 60"), menu);
        assertTrue(menu.contains("27. Adicional Peptona Villar - desde S/ 30"), menu);
        assertTrue(!menu.contains("Servicio apagado"), "los servicios inactivos no se ofrecen");
        assertTrue(bot.responder(TEL, "1").contains("fecha"));
        assertTrue(bot.responder(TEL, FECHA).contains("hora"));
        String resumen = bot.responder(TEL, "4pm");
        assertTrue(resumen.contains("María Pérez") && resumen.contains("16:00") && resumen.contains("Total S/ 60"), resumen);

        String fin = bot.responder(TEL, "sí");

        assertTrue(fin.contains("#7") && fin.contains("pendiente"), fin);
        ArgumentCaptor<ReservaDto.Request> cap = ArgumentCaptor.forClass(ReservaDto.Request.class);
        verify(reservaService).guardar(eq(null), cap.capture());
        ReservaDto.Request r = cap.getValue();
        assertNull(r.idCliente());
        assertEquals("María", r.clienteNuevo().nombres());
        assertEquals("Pérez", r.clienteNuevo().apellidos());
        assertEquals(TEL, r.clienteNuevo().telefono());
        assertEquals("maria@mail.com", r.clienteNuevo().correo());
        assertEquals(LocalTime.of(16, 0), r.horaInicio());
        assertEquals("whatsapp", r.origen());
        assertEquals("pendiente", r.estado());
        assertEquals(1, r.servicios().size());
        assertEquals(1, r.servicios().get(0).idServicio());
    }

    @Test
    void clienteQueYaExisteSaltaSusDatosYSeReutiliza() {
        Cliente c = new Cliente();
        c.setIdCliente(42);
        c.setNombres("Ana");
        when(clienteRepo.findFirstByNegocio_IdNegocioAndTelefonoIn(eq(1), anyCollection())).thenReturn(Optional.of(c));
        when(reservaService.guardar(any(), any())).thenReturn(reservaDto());

        String saludo = bot.responder(TEL, "hola");
        assertTrue(saludo.contains("Ana") && saludo.contains("1. Simple"), saludo);
        bot.responder(TEL, "1");
        bot.responder(TEL, FECHA);
        bot.responder(TEL, "16:00");
        bot.responder(TEL, "si");

        ArgumentCaptor<ReservaDto.Request> cap = ArgumentCaptor.forClass(ReservaDto.Request.class);
        verify(reservaService).guardar(eq(null), cap.capture());
        assertEquals(42, cap.getValue().idCliente());
        assertNull(cap.getValue().clienteNuevo());
    }

    @Test
    void sePuedenElegirVariosServiciosYElTotalDiceDesde() {
        when(reservaService.guardar(any(), any())).thenReturn(reservaDto());

        String resumen = hastaElResumen("1, 27");
        assertTrue(resumen.contains("Total desde S/ 90"), resumen);
        bot.responder(TEL, "si");

        ArgumentCaptor<ReservaDto.Request> cap = ArgumentCaptor.forClass(ReservaDto.Request.class);
        verify(reservaService).guardar(eq(null), cap.capture());
        assertEquals(List.of(1, 27), cap.getValue().servicios().stream().map(ReservaDto.LineaRequest::idServicio).toList());
    }

    // ---- errores de la clienta
    @Test
    void servicioQueNoExisteOEstaInactivoSeVuelveAPedir() {
        bot.responder(TEL, "hola");
        bot.responder(TEL, "maría");
        bot.responder(TEL, "pérez");
        bot.responder(TEL, "no");
        assertTrue(bot.responder(TEL, "99").contains("No encontré"));
        assertTrue(bot.responder(TEL, "2").contains("No encontré"));
        assertTrue(bot.responder(TEL, "quiero masajes").contains("número"));
        assertTrue(bot.responder(TEL, "1").contains("fecha"));
    }

    @Test
    void fechaYHoraInvalidasSeVuelvenAPedir() {
        bot.responder(TEL, "hola");
        bot.responder(TEL, "maría");
        bot.responder(TEL, "pérez");
        bot.responder(TEL, "maria@mail.com");
        bot.responder(TEL, "1");
        assertTrue(bot.responder(TEL, "pronto").contains("No entendí la fecha"));
        assertTrue(bot.responder(TEL, "01/01/2020").contains("ya pasó"));
        assertTrue(bot.responder(TEL, "31/02/2030").contains("No entendí la fecha"));
        assertTrue(bot.responder(TEL, FECHA).contains("hora"));
        assertTrue(bot.responder(TEL, "a las cuatro").contains("No entendí la hora"));
        assertTrue(bot.responder(TEL, "4pm").contains("Revisa tu reserva"));
    }

    @Test
    void nombreOCorreoInvalidosSeVuelvenAPedir() {
        bot.responder(TEL, "hola");
        assertTrue(bot.responder(TEL, "12345").contains("No pude leer tu nombre"));
        bot.responder(TEL, "maría");
        assertTrue(bot.responder(TEL, "@@").contains("No pude leer tus apellidos"));
        bot.responder(TEL, "pérez");
        assertTrue(bot.responder(TEL, "maria@").contains("no parece válido"));
        assertTrue(bot.responder(TEL, "maria@mail.com").contains("1. Simple"));
    }

    // ---- control de la conversacion
    @Test
    void cancelarBorraLaConversacionYHolaEmpiezaDeNuevo() {
        bot.responder(TEL, "hola");
        bot.responder(TEL, "maría");
        assertTrue(bot.responder(TEL, "CANCELAR").contains("cancelé"));
        assertTrue(bot.responder(TEL, "hola").contains("nombre"));
        verify(reservaService, never()).guardar(any(), any());
    }

    @Test
    void sinSaludoYSinConversacionSoloSeOfreceReservar() {
        String r = bot.responder(TEL, "gracias");
        assertTrue(r.contains("reservar"), r);
        verify(reservaService, never()).guardar(any(), any());
    }

    @Test
    void respondiendoNoAlResumenSePideOtraFecha() {
        hastaElResumen("1");
        assertTrue(bot.responder(TEL, "no").contains("fecha"));
        assertTrue(bot.responder(TEL, FECHA).contains("hora"));
        assertTrue(bot.responder(TEL, "10am").contains("Revisa tu reserva"));
        assertTrue(bot.responder(TEL, "tal vez").contains("SI"));
    }

    // ---- errores al guardar
    @Test
    void siElHorarioEstaOcupadoSePideOtraFechaYSeReintenta() {
        when(reservaService.guardar(any(), any()))
                .thenThrow(new ReservaException(HttpStatus.CONFLICT, "Ya hay otra reserva en ese horario."))
                .thenReturn(reservaDto());
        hastaElResumen("1");

        String r = bot.responder(TEL, "si");
        assertTrue(r.contains("Ya hay otra reserva") && r.contains("fecha"), r);
        assertTrue(bot.responder(TEL, FECHA).contains("hora"));
        bot.responder(TEL, "5pm");
        assertTrue(bot.responder(TEL, "si").contains("#7"));
        verify(reservaService, times(2)).guardar(any(), any());
    }

    @Test
    void otroErrorDeReservaCierraLaConversacion() {
        when(reservaService.guardar(any(), any()))
                .thenThrow(new ReservaException(HttpStatus.BAD_REQUEST, "El servicio está inactivo."));
        hastaElResumen("1");

        String r = bot.responder(TEL, "si");
        assertTrue(r.contains("El servicio está inactivo") && r.contains("hola"), r);
        assertTrue(bot.responder(TEL, "gracias").contains("reservar"));
    }
}
