package pe.upn.alanaspa.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Procesa lo que Meta envia al webhook. Por cada mensaje de texto de la clienta, el asistente
 * (BotReservaService) decide la respuesta y se le envia por WhatsApp. Los avisos de estado
 * (entregado, leido...) se ignoran.
 */
@Service
public class WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);

    private final ObjectMapper mapper;
    private final BotReservaService bot;
    private final WhatsAppClient cliente;

    /** Meta reintenta si no recibe 200 a tiempo: recordamos los ultimos mensajes para no procesarlos dos veces. */
    private final Set<String> vistos = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<String, Boolean>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > 1000;
                }
            }));

    public WhatsAppService(ObjectMapper mapper, BotReservaService bot, WhatsAppClient cliente) {
        this.mapper = mapper;
        this.bot = bot;
        this.cliente = cliente;
    }

    /** Recibe el JSON completo del webhook. */
    public void procesar(String json) throws Exception {
        JsonNode raiz = mapper.readTree(json);
        for (JsonNode entry : raiz.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                for (JsonNode msg : change.path("value").path("messages")) {
                    procesarMensaje(msg);
                }
            }
        }
    }

    private void procesarMensaje(JsonNode msg) {
        String id = msg.path("id").asText("");
        String de = msg.path("from").asText("");
        if (de.isBlank()) return;
        if (!id.isBlank() && !vistos.add(id)) {
            log.info("[WhatsApp] Mensaje {} repetido: se ignora.", id);
            return;
        }

        if (!"text".equals(msg.path("type").asText())) {
            cliente.enviarTexto(de, "Por ahora solo puedo leer mensajes de texto 🙂 Escribe *hola* para reservar tu cita.");
            return;
        }

        String texto = msg.path("text").path("body").asText("");
        String telefono = TelefonoPe.normalizar(de);
        String respuesta;
        try {
            respuesta = bot.responder(telefono, texto);
        } catch (Exception e) {
            log.error("[WhatsApp] El asistente falló", e);
            respuesta = "Tuvimos un problema 😔 Escribe *hola* para intentarlo de nuevo.";
        }
        cliente.enviarTexto(de, respuesta);
    }
}
