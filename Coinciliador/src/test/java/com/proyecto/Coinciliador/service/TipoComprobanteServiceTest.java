package com.proyecto.Coinciliador.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.proyecto.Coinciliador.model.ResultadoReconocimiento.NoReconocido;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.Reconocido;
import com.proyecto.Coinciliador.repository.CatalogoTipoComprobanteArchivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TipoComprobanteServiceTest {

    private final ITipoComprobanteService servicio =
            new TipoComprobanteService(new CatalogoTipoComprobanteArchivoRepository());

    @ParameterizedTest
    @ValueSource(strings = {"001", "1", " 1 ", "000000000000000000001"})
    void unCodigoDelCatalogoSeReconoceConOSinCeros(String valor) {
        assertThat(servicio.reconocer(valor)).isInstanceOfSatisfying(Reconocido.class, resultado -> {
            assertThat(resultado.tipo().codigo()).isEqualTo(1);
            assertThat(resultado.tipo().nombreOficial()).isEqualTo("FACTURAS A");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "00", "14", " 14 "})
    void unCodigoQueNoEstaEnElCatalogoNoSeReconoce(String valor) {
        assertThat(servicio.reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    /** Con guion, raya corta o raya larga; con espacios comunes, duros o saltos de línea. */
    @ParameterizedTest
    @ValueSource(strings = {"1 - Factura A", "001-FC A", "1 – FACTURAS A", "1 — Factura A",
            "1 - Factura A", " 1 - Factura A ", "1 - Factura\nA"})
    void unCodigoSeguidoDeUnTextoDeSuMismoTipoSeReconoce(String valor) {
        assertThat(servicio.reconocer(valor)).isInstanceOfSatisfying(Reconocido.class,
                resultado -> assertThat(resultado.tipo().codigo()).isEqualTo(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1 - Factura B", " 1 - Factura B ", "999 - Factura A", "1-0", "1 -", "1 - ..."})
    void unCodigoConUnTextoQueNoCorrespondeNoSeReconoce(String valor) {
        assertThat(servicio.reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    /** Es un código válido (el 1 con 100 ceros adelante): solo lo rechaza el largo. */
    @Test
    void unValorDe101CaracteresNoSeReconoce() {
        String valor = "0".repeat(100) + "1";

        assertThat(servicio.reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    @Test
    void unCodigoDe100CaracteresSeReconoce() {
        assertThat(servicio.reconocer("0".repeat(99) + "1")).isInstanceOf(Reconocido.class);
    }

    @Test
    void unValorNuloNoSeReconoceYVuelveVacio() {
        assertThat(servicio.reconocer(null)).isEqualTo(new NoReconocido(""));
    }
}
