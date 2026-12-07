package pe.upn.alanaspa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Ajustes de la WhatsApp Cloud API (vienen de application.properties / variables de entorno). */
@Component
public class WhatsAppProperties {

    @Value("${alana.whatsapp.verify-token:}")
    private String verifyToken;

    @Value("${alana.whatsapp.app-secret:}")
    private String appSecret;

    @Value("${alana.whatsapp.verify-signature:true}")
    private boolean verifySignature;

    @Value("${alana.whatsapp.access-token:}")
    private String accessToken;

    @Value("${alana.whatsapp.phone-number-id:}")
    private String phoneNumberId;

    @Value("${alana.whatsapp.graph-version:v21.0}")
    private String graphVersion;

    public String getVerifyToken() { return verifyToken; }
    public String getAppSecret() { return appSecret; }
    public boolean isVerifySignature() { return verifySignature; }
    public String getAccessToken() { return accessToken; }
    public String getPhoneNumberId() { return phoneNumberId; }
    public String getGraphVersion() { return graphVersion; }

    /** true si hay datos suficientes para enviar mensajes a la clienta. */
    public boolean puedeEnviar() {
        return !accessToken.isBlank() && !phoneNumberId.isBlank();
    }
}
