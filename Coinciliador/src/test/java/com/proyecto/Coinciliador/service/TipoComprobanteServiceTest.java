package com.proyecto.Coinciliador.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.proyecto.Coinciliador.helper.CatalogoHelper;
import com.proyecto.Coinciliador.model.CatalogoTiposComprobante;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.NoReconocido;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.Reconocido;
import com.proyecto.Coinciliador.model.TipoComprobante;
import com.proyecto.Coinciliador.repository.CatalogoTipoComprobanteArchivoRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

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
    @ValueSource(strings = {"1 - Factura B", " 1 - Factura B ", "999 - Factura A", "1-0", "1 -", "1 - ...",
            "1 - Factura Aß"})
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

    /** Nombres oficiales y abreviaturas; el último nombre pasa los 50 caracteres de la vista previa. */
    @ParameterizedTest
    @CsvSource({
            "Fact. A, 1", "FACT A, 1", "fact-a, 1", "Fáct A, 1", "Fact.A, 1",
            "FC A, 1", "FCA, 1", "Factura A, 1", "FACTURAS A, 1", "Facturas A, 1", "' FC A ', 1",
            "N/C A, 3", "FC E, 19",
            "LIQUIDACION PRIMARIA DE GRANOS, 33", "033, 33",
            "COMPROBANTES “A” DE COMPRA PRIMARIA PARA EL SECTOR PESQUERO MARITIMO, 23"})
    void unNombreOUnaAbreviaturaDeUnSoloTipoSeReconoce(String valor, int codigo) {
        assertThat(servicio.reconocer(valor)).isInstanceOfSatisfying(Reconocido.class,
                resultado -> assertThat(resultado.tipo().codigo()).isEqualTo(codigo));
    }

    @ParameterizedTest
    @ValueSource(strings = {"FCE", "NC", "Factura", "Presupuesto", "+1", "-1", "1.0", "1,5", "1,00", "1A",
            "FC A 0001-00001234", "FC Aß", "FC Aø", "FC Aº", "FÇ A"})
    void unaFormaQueNoEsDeNingunTipoNoSeReconoce(String valor) {
        assertThat(servicio.reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "-", "..."})
    void unValorVacioOConFormaNormalizadaVaciaNoSeReconoce(String valor) {
        assertThat(servicio.reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    /** El catálogo real no tiene nombres repetidos: hace falta uno inventado (RF-9). */
    @ParameterizedTest
    @ValueSource(strings = {"COMPROBANTE REPETIDO", "Comprobante-repetido."})
    void unNombreDeDosTiposNoSeReconoce(String valor) {
        assertThat(conNombreRepetido().reconocer(valor)).isEqualTo(new NoReconocido(valor));
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 2", "1 - Comprobante repetido, 1", "2 - Comprobante repetido, 2"})
    void conUnNombreRepetidoCadaCodigoSigueSirviendo(String valor, int codigo) {
        assertThat(conNombreRepetido().reconocer(valor)).isInstanceOfSatisfying(Reconocido.class,
                resultado -> assertThat(resultado.tipo().codigo()).isEqualTo(codigo));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void reconocerNoEscribeElValorEnLaSalida(CapturedOutput salida) {
        servicio.reconocer("VALOR-SECRETO-123");

        assertThat(salida.getAll()).doesNotContain("VALOR-SECRETO-123");
    }

    private static ITipoComprobanteService conNombreRepetido() {
        CatalogoTiposComprobante catalogo = CatalogoHelper.armar(List.of(
                new TipoComprobante(1, "COMPROBANTE REPETIDO", List.of()),
                new TipoComprobante(2, "COMPROBANTE REPETIDO", List.of())));
        return new TipoComprobanteService(() -> catalogo);
    }
}
