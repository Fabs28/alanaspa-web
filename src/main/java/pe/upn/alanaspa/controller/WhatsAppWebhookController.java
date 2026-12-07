package pe.upn.alanaspa.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.config.WhatsAppProperties;
import pe.upn.alanaspa.service.WhatsAppService;

/**
 * Webhook de la WhatsApp Cloud API (Meta).
 *  GET  -> Meta lo llama una sola vez al registrar la URL, para comprobar el verify token.
 *  POST -> Meta envia aqui cada mensaje de la clienta (y los avisos de estado).
 * Es publico (Meta no tiene sesion ni CSRF); la seguridad es la firma X-Hub-Signature-256.
 */
@RestController
@RequestMapping("/api/whatsapp/webhook")
public class WhatsAppWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final WhatsAppProperties props;
    private final WhatsAppService service;

    public WhatsAppWebhookController(WhatsAppProperties props, WhatsAppService service) {
        this.props = props;
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<String> verificar(@RequestParam(name = "hub.mode", required = false) String modo,
                                            @RequestParam(name = "hub.verify_token", required = false) String token,
                                            @RequestParam(name = "hub.challenge", required = false) String desafio) {
        String esperado = props.getVerifyToken();
        if ("subscribe".equals(modo) && token != null && !esperado.isBlank() && iguales(esperado, token)) {
            return ResponseEntity.ok(desafio == null ? "" : desafio);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Token de verificación incorrecto");
    }

    @PostMapping
    public ResponseEntity<String> recibir(@RequestBody String cuerpo,
                                          @RequestHeader(name = "X-Hub-Signature-256", required = false) String firma) {
        if (props.isVerifySignature() && !firmaValida(cuerpo, firma)) {
            log.warn("[WhatsApp] POST rechazado: firma ausente o inválida.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Firma inválida");
        }
        try {
            service.procesar(cuerpo);
        } catch (Exception e) {
            // Siempre 200: si respondemos error, Meta reintenta el mismo mensaje una y otra vez.
            log.error("[WhatsApp] Error procesando el webhook", e);
        }
        return ResponseEntity.ok("EVENT_RECEIVED");
    }

    // ---------------------------------------------------------------- firma

    private boolean firmaValida(String cuerpo, String cabecera) {
        String secreto = props.getAppSecret();
        if (secreto.isBlank() || cabecera == null || !cabecera.startsWith("sha256=")) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String calculada = HexFormat.of().formatHex(mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8)));
            return iguales(calculada, cabecera.substring("sha256=".length()).toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    /** Comparacion en tiempo constante (evita ataques por tiempo de respuesta). */
    private static boolean iguales(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
