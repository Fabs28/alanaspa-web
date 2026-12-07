package pe.upn.alanaspa.service;

import java.util.List;

/**
 * Telefonos de Peru. WhatsApp entrega "51987654321" (con codigo de pais, sin +);
 * en la base se guardan los 9 digitos: "987654321".
 */
public final class TelefonoPe {

    private TelefonoPe() {}

    /** Deja solo digitos y quita el 51 del inicio cuando el numero tiene 11 digitos. */
    public static String normalizar(String crudo) {
        String d = crudo == null ? "" : crudo.replaceAll("\\D", "");
        return (d.length() == 11 && d.startsWith("51")) ? d.substring(2) : d;
    }

    /** Formas en que pudo quedar guardado el mismo numero (por si la administradora lo escribio con codigo de pais). */
    public static List<String> variantes(String nueveDigitos) {
        return List.of(nueveDigitos, "51" + nueveDigitos, "+51" + nueveDigitos);
    }
}
