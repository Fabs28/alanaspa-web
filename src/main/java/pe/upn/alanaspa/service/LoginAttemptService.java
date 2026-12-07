package pe.upn.alanaspa.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita intentos por combinación de correo e IP.
 * En producción conviene sustituir el almacenamiento en memoria por uno persistente/compartido.
 */
@Service
public class LoginAttemptService {
    private static final int MAX_INTENTOS = 5;
    private static final Duration TIEMPO_BLOQUEO = Duration.ofMinutes(5);

    private static class Estado {
        int fallidos;
        Instant bloqueadoHasta;
    }

    private final ConcurrentHashMap<String, Estado> intentos = new ConcurrentHashMap<>();

    public synchronized int intentosRestantes(String clave) {
        Estado estado = intentos.get(clave);
        if (estado == null) return MAX_INTENTOS;
        limpiarBloqueoVencido(estado);
        return Math.max(0, MAX_INTENTOS - estado.fallidos);
    }

    public synchronized long segundosBloqueados(String clave) {
        Estado estado = intentos.get(clave);
        if (estado == null || estado.bloqueadoHasta == null) return 0;
        long segundos = Duration.between(Instant.now(), estado.bloqueadoHasta).toSeconds();
        if (segundos <= 0) {
            intentos.remove(clave);
            return 0;
        }
        return segundos;
    }

    public synchronized int registrarFallo(String clave) {
        Estado estado = intentos.computeIfAbsent(clave, k -> new Estado());
        limpiarBloqueoVencido(estado);
        estado.fallidos++;
        if (estado.fallidos >= MAX_INTENTOS) {
            estado.bloqueadoHasta = Instant.now().plus(TIEMPO_BLOQUEO);
        }
        return Math.max(0, MAX_INTENTOS - estado.fallidos);
    }

    public synchronized void registrarExito(String clave) {
        intentos.remove(clave);
    }

    private void limpiarBloqueoVencido(Estado estado) {
        if (estado.bloqueadoHasta != null && !Instant.now().isBefore(estado.bloqueadoHasta)) {
            estado.fallidos = 0;
            estado.bloqueadoHasta = null;
        }
    }
}
