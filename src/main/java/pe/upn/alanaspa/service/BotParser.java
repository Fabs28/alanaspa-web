package pe.upn.alanaspa.service;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lee lo que escribe la clienta en WhatsApp (texto libre) y lo convierte en datos.
 * No depende de Spring ni de la base de datos: se prueba sola.
 */
public final class BotParser {

    private BotParser() {}

    private static final Pattern FECHA = Pattern.compile("(\\d{1,2})\\s*[/\\-.]\\s*(\\d{1,2})(?:\\s*[/\\-.]\\s*(\\d{2,4}))?");
    private static final Pattern HORA = Pattern.compile("(\\d{1,2})(?:\\s*[:.h]\\s*(\\d{2}))?\\s*(am|pm|a\\.?m\\.?|p\\.?m\\.?)?");
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern NOMBRE = Pattern.compile("^[\\p{L}][\\p{L} .'-]{1,59}$");
    private static final Pattern NUMERO = Pattern.compile("\\d+");

    private static final List<String> SALUDOS = List.of("hola", "buen", "reserv", "cita", "agendar", "quiero",
            "informacion", "menu", "ayuda", "precio", "servicio", "turno", "empezar", "inicio");

    /** Minusculas, sin tildes y sin espacios sobrantes: "  Sí! " -> "si!" */
    public static String normalizar(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase().trim().replaceAll("\\s+", " ");
    }

    /** Quita signos de los extremos para comparar palabras sueltas: "si!" -> "si" */
    private static String palabra(String s) {
        return normalizar(s).replaceAll("^[^a-z0-9]+|[^a-z0-9]+$", "");
    }

    public static boolean esCancelar(String s) {
        String p = palabra(s);
        return p.equals("cancelar") || p.equals("salir") || p.equals("cancela");
    }

    public static boolean esReiniciar(String s) {
        String p = palabra(s);
        return p.equals("reiniciar") || p.equals("empezar de nuevo");
    }

    public static boolean esSi(String s) {
        String p = palabra(s);
        return p.equals("si") || p.equals("confirmo") || p.equals("confirmar") || p.equals("ok")
                || p.equals("dale") || p.equals("listo") || p.equals("correcto") || p.equals("yes");
    }

    public static boolean esNo(String s) {
        String p = palabra(s);
        return p.equals("no") || p.equals("corregir") || p.equals("cambiar");
    }

    public static boolean esLista(String s) {
        String p = palabra(s);
        return p.equals("lista") || p.equals("servicios") || p.equals("menu");
    }

    /** ¿El mensaje parece un saludo o una intencion de reservar? */
    public static boolean esInicio(String s) {
        String n = normalizar(s);
        if (n.isEmpty()) return false;
        for (String k : SALUDOS) {
            if (n.contains(k)) return true;
        }
        return false;
    }

    public static Optional<String> nombre(String s) {
        String t = s == null ? "" : s.trim().replaceAll("\\s+", " ");
        if (!NOMBRE.matcher(t).matches()) return Optional.empty();
        StringBuilder sb = new StringBuilder();
        for (String w : t.split(" ")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase());
        }
        return Optional.of(sb.toString());
    }

    public static Optional<String> correo(String s) {
        String t = s == null ? "" : s.trim().toLowerCase();
        return CORREO.matcher(t).matches() ? Optional.of(t) : Optional.empty();
    }

    /** Todos los numeros del mensaje, sin repetir: "1, 27 y 5" -> [1, 27, 5] */
    public static List<Integer> numeros(String s) {
        List<Integer> r = new ArrayList<>();
        Matcher m = NUMERO.matcher(s == null ? "" : s);
        while (m.find()) {
            if (m.group().length() > 6) continue;
            int n = Integer.parseInt(m.group());
            if (!r.contains(n)) r.add(n);
        }
        return r;
    }

    /**
     * "hoy", "mañana", "pasado mañana", "20/12", "20-12-2026", "5/1/27".
     * Sin año, usa el actual (o el siguiente si la fecha ya pasó este año).
     * Devuelve vacio si no se entiende o la fecha no existe (31/02).
     */
    public static Optional<LocalDate> fecha(String texto, LocalDate hoy) {
        String n = normalizar(texto);
        if (n.matches("^hoy\\W*$")) return Optional.of(hoy);
        if (n.matches("^pasado\\s+manana\\W*$")) return Optional.of(hoy.plusDays(2));
        if (n.matches("^manana\\W*$")) return Optional.of(hoy.plusDays(1));
        Matcher m = FECHA.matcher(n);
        if (!m.find()) return Optional.empty();
        try {
            int dia = Integer.parseInt(m.group(1));
            int mes = Integer.parseInt(m.group(2));
            if (m.group(3) != null) {
                int anio = Integer.parseInt(m.group(3));
                if (m.group(3).length() == 2) anio += 2000;
                return Optional.of(LocalDate.of(anio, mes, dia));
            }
            LocalDate f = LocalDate.of(hoy.getYear(), mes, dia);
            if (f.isBefore(hoy)) f = f.plusYears(1);
            return Optional.of(f);
        } catch (DateTimeException | NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * "16:00", "16", "4pm", "4:30 pm", "10am", "4.30". Sin am/pm, de 1 a 7 se entiende como la tarde
     * (nadie reserva a la 1 de la madrugada): "4" -> 16:00.
     */
    public static Optional<LocalTime> hora(String texto) {
        String n = normalizar(texto).replaceAll("\\s*(horas|hrs|hs|h)$", "");
        Matcher m = HORA.matcher(n);
        if (!m.matches()) return Optional.empty();
        int h = Integer.parseInt(m.group(1));
        int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        String suf = m.group(3) == null ? "" : m.group(3).replace(".", "");
        if (min > 59) return Optional.empty();
        if (suf.equals("pm")) {
            if (h < 1 || h > 12) return Optional.empty();
            if (h < 12) h += 12;
        } else if (suf.equals("am")) {
            if (h < 1 || h > 12) return Optional.empty();
            if (h == 12) h = 0;
        } else {
            if (h > 23) return Optional.empty();
            if (h >= 1 && h <= 7) h += 12;
        }
        return Optional.of(LocalTime.of(h, min));
    }
}
