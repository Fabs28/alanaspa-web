package pe.upn.alanaspa.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import pe.upn.alanaspa.service.ReservaException;

/** Convierte los errores de reservas en { "error": "mensaje" }, igual que los otros controladores. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ReservaException.class)
    public ResponseEntity<Map<String, String>> reserva(ReservaException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("error", e.getMessage()));
    }
}
