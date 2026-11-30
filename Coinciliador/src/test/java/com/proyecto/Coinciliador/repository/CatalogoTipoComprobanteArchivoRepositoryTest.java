package com.proyecto.Coinciliador.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.proyecto.Coinciliador.model.TipoComprobante;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CatalogoTipoComprobanteArchivoRepositoryTest {

    /** Maven corre los tests desde la carpeta del proyecto (plan 003, D7). */
    private static final Path SPEC = Path.of("specs", "003-tipos-comprobante", "spec.md");

    private static final Pattern FILA = Pattern.compile("\\| (\\d{3}) \\| (.+) \\| (.+) \\|");

    @Test
    void elCatalogoRealTiene121Tipos() {
        assertThat(new CatalogoTipoComprobanteArchivoRepository().catalogo().porCodigo()).hasSize(121);
    }

    @Test
    void elCatalogoRealCoincideFilaPorFilaConElAnexoA() throws IOException {
        var catalogo = new CatalogoTipoComprobanteArchivoRepository().catalogo();

        assertThat(catalogo.porCodigo().values()).containsExactlyInAnyOrderElementsOf(anexoA());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "001\tFACTURAS A\tFC A\n006\tFACTURAS B\tFC A\n",
        "001\tFACTURAS A\n"
    })
    void unCatalogoInvalidoLanzaIllegalState(String contenido) {
        assertThatIllegalStateException()
                .isThrownBy(() -> new CatalogoTipoComprobanteArchivoRepository(new StringReader(contenido)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\n\n", "   \n\t\n"})
    void unCatalogoSinTiposLanzaIllegalState(String contenido) {
        assertThatIllegalStateException()
                .isThrownBy(() -> new CatalogoTipoComprobanteArchivoRepository(new StringReader(contenido)))
                .withMessageContaining("catálogo");
    }

    private static List<TipoComprobante> anexoA() throws IOException {
        return Files.readAllLines(SPEC).stream()
                .map(FILA::matcher)
                .filter(fila -> fila.matches())
                .map(fila -> tipo(fila.toMatchResult()))
                .toList();
    }

    private static TipoComprobante tipo(MatchResult fila) {
        String abreviaturas = fila.group(3);
        List<String> lista = abreviaturas.equals("—") ? List.of() : List.of(abreviaturas.split(" · "));
        return new TipoComprobante(Integer.parseInt(fila.group(1)), fila.group(2), lista);
    }
}
