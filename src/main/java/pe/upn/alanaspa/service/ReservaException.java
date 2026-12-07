package pe.upn.alanaspa.service;

import org.springframework.http.HttpStatus;

/** Error de negocio de reservas: se convierte en { "error": "..." } con su codigo HTTP. */
public class ReservaException extends RuntimeException {

    private final HttpStatus status;

    public ReservaException(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
