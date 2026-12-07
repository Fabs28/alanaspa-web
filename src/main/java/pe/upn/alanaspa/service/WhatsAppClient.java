package pe.upn.alanaspa.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import pe.upn.alanaspa.config.WhatsAppProperties;

/**
 * Envia mensajes a la clienta con la Graph API de Meta.
 * Si no hay access token configurado, solo escribe el mensaje en el log (sirve para probar con Postman).
 * Nunca lanza excepciones: un fallo al responder no debe romper el registro de la reserva.
 */
@Component
public class WhatsAppClient {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppClient.class);

    private final WhatsAppProperties props;
    private final RestClient http = RestClient.create();

    public WhatsAppClient(WhatsAppProperties props) {
        this.props = props;
    }

    public void enviarTexto(String para, String texto) {
        Map<String, Object> body = base(para);
        body.put("type", "text");
        body.put("text", Map.of("body", texto));
        enviar(body);
    }

    private Map<String, Object> base(String para) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messaging_product", "whatsapp");
        body.put("recipient_type", "individual");
        body.put("to", para);
        return body;
    }

    private void enviar(Map<String, Object> body) {
        if (!props.puedeEnviar()) {
            log.info("[WhatsApp] (sin access token: solo log) -> {}", body);
            return;
        }
        String url = "https://graph.facebook.com/" + props.getGraphVersion() + "/"
                + props.getPhoneNumberId() + "/messages";
        try {
            http.post().uri(url)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getAccessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("[WhatsApp] No se pudo enviar el mensaje: {}", e.getMessage());
        }
    }
}
