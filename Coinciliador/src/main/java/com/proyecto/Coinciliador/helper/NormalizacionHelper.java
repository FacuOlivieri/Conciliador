package com.proyecto.Coinciliador.helper;

import static java.util.stream.Collectors.joining;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Funciones puras que dejan un texto listo para comparar tipos de comprobante (RF-3, RF-5, RF-10). */
public final class NormalizacionHelper {

    /** Letras y dígitos de cualquier alfabeto, con sus marcas; una marca suelta es un signo. */
    private static final Pattern PALABRA = Pattern.compile("[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}\\p{M}]*");

    private NormalizacionHelper() {
    }

    /** Minúsculas, sin tildes ni diéresis y solo palabras de letras y dígitos separadas por un espacio. */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return PALABRA.matcher(quitarTildes(texto.toLowerCase(Locale.ROOT)))
                .results()
                .map(MatchResult::group)
                .collect(joining(" "));
    }

    /** Quita los espacios de los extremos, también el espacio duro, que {@code strip()} deja. */
    public static String recortar(String texto) {
        return texto.replaceAll("(?U)^\\s+|\\s+$", "");
    }

    private static String quitarTildes(String texto) {
        String descompuesto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        // Solo el acento agudo y la diéresis; NFC vuelve a unir las demás marcas (ñ, ç).
        String sinMarcas = descompuesto.replaceAll("[\\u0301\\u0308]", "");
        return Normalizer.normalize(sinMarcas, Normalizer.Form.NFC);
    }
}
