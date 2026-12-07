package pe.upn.alanaspa;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import pe.upn.alanaspa.config.WhatsAppProperties;
import pe.upn.alanaspa.controller.WhatsAppWebhookController;
import pe.upn.alanaspa.service.BotReservaService;
import pe.upn.alanaspa.service.WhatsAppClient;
import pe.upn.alanaspa.service.WhatsAppService;

/** Webhook: verificacion de Meta, firma, lectura del JSON y envio de la respuesta del asistente. */
class WhatsAppWebhookTest {

    static final String SECRETO = "secreto-de-prueba";

    BotReservaService bot = mock(BotReservaService.class);
    WhatsAppClient wa = mock(WhatsAppClient.class);
    WhatsAppProperties props = new WhatsAppProperties();
    WhatsAppService service;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        ReflectionTestUtils.setField(props, "verifyToken", "mi-token");
        ReflectionTestUtils.setField(props, "appSecret", SECRETO);
        ReflectionTestUtils.setField(props, "verifySignature", true);
        service = new WhatsAppService(new ObjectMapper(), bot, wa);
        mvc = MockMvcBuilders.standaloneSetup(new WhatsAppWebhookController(props, service)).build();
    }

    // ---- helpers
    static String mensaje(String wamid, String from, String tipo, String texto) {
        String cuerpo = "text".equals(tipo) ? ",\"text\":{\"body\":\"" + texto + "\"}" : "";
        return ("{\"entry\":[{\"changes\":[{\"value\":{\"contacts\":[{\"profile\":{\"name\":\"Mari\"},\"wa_id\":\"%s\"}],"
                + "\"messages\":[{\"from\":\"%s\",\"id\":\"%s\",\"type\":\"%s\"%s}]}}]}]}")
                .formatted(from, from, wamid, tipo, cuerpo);
    }

    static String firma(String cuerpo) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8)));
    }

    // ---- servicio
    @Test
    void textoDeLaClientaSeEntregaAlAsistenteConTelefonoNormalizadoYSeResponde() throws Exception {
        when(bot.responder("987654321", "hola")).thenReturn("¡Hola! ¿Cuál es tu nombre?");

        service.procesar(mensaje("wamid.1", "51987654321", "text", "hola"));

        verify(bot).responder("987654321", "hola");
        verify(wa).enviarTexto("51987654321", "¡Hola! ¿Cuál es tu nombre?");
    }

    @Test
    void mensajeRepetidoPorReintentoDeMetaSeProcesaUnaSolaVez() throws Exception {
        when(bot.responder(anyString(), anyString())).thenReturn("ok");
        String json = mensaje("wamid.2", "51987654321", "text", "hola");

        service.procesar(json);
        service.procesar(json);

        verify(bot, times(1)).responder(anyString(), anyString());
        verify(wa, times(1)).enviarTexto(anyString(), anyString());
    }

    @Test
    void siNoEsTextoSeAvisaYNoSeLlamaAlAsistente() throws Exception {
        service.procesar(mensaje("wamid.3", "51987654321", "image", ""));

        verify(bot, never()).responder(anyString(), anyString());
        verify(wa).enviarTexto(eq("51987654321"), anyString());
    }

    @Test
    void siElAsistenteFallaLaClientaRecibeUnMensajeAmable() throws Exception {
        when(bot.responder(anyString(), anyString())).thenThrow(new IllegalStateException("boom"));

        service.procesar(mensaje("wamid.4", "51987654321", "text", "hola"));

        verify(wa).enviarTexto(eq("51987654321"), anyString());
    }

    @Test
    void avisosDeEstadoSeIgnoran() throws Exception {
        service.procesar("{\"entry\":[{\"changes\":[{\"value\":{\"statuses\":[{\"id\":\"x\",\"status\":\"read\"}]}}]}]}");

        verify(bot, never()).responder(anyString(), anyString());
        verify(wa, never()).enviarTexto(anyString(), anyString());
    }

    // ---- controller: verificacion y firma
    @Test
    void getVerificaElTokenYDevuelveElDesafio() throws Exception {
        mvc.perform(get("/api/whatsapp/webhook").param("hub.mode", "subscribe")
                        .param("hub.verify_token", "mi-token").param("hub.challenge", "12345"))
                .andExpect(status().isOk()).andExpect(content().string("12345"));
        mvc.perform(get("/api/whatsapp/webhook").param("hub.mode", "subscribe")
                        .param("hub.verify_token", "otro").param("hub.challenge", "12345"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postSinFirmaOConFirmaMalaSeRechaza() throws Exception {
        String json = mensaje("wamid.5", "51987654321", "text", "hola");
        mvc.perform(post("/api/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Hub-Signature-256", "sha256=00").content(json))
                .andExpect(status().isForbidden());
        verify(bot, never()).responder(anyString(), anyString());
    }

    @Test
    void postConFirmaValidaSeProcesa() throws Exception {
        when(bot.responder(anyString(), anyString())).thenReturn("hola!");
        String json = mensaje("wamid.6", "51987654321", "text", "hola");

        mvc.perform(post("/api/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Hub-Signature-256", firma(json)).content(json))
                .andExpect(status().isOk());

        verify(wa).enviarTexto("51987654321", "hola!");
    }
}
