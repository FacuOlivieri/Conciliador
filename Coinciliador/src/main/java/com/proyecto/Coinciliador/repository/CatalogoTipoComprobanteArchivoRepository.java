package com.proyecto.Coinciliador.repository;

import com.proyecto.Coinciliador.helper.CatalogoHelper;
import com.proyecto.Coinciliador.model.CatalogoTiposComprobante;
import com.proyecto.Coinciliador.model.TipoComprobante;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Lee una sola vez, al arrancar, el catálogo incluido en la aplicación (RF-1, RNF-1). Si falta, no
 * tiene ningún tipo o no cumple RF-2 lanza {@code IllegalStateException} y la aplicación no arranca.
 */
@Repository
public class CatalogoTipoComprobanteArchivoRepository implements ICatalogoTipoComprobanteRepository {

    private static final String RUTA = "/catalogo/tipos-comprobante.tsv";

    private final CatalogoTiposComprobante catalogo;

    public CatalogoTipoComprobanteArchivoRepository() {
        this(abrirRecurso());
    }

    CatalogoTipoComprobanteArchivoRepository(Reader origen) {
        this.catalogo = leer(origen);
    }

    @Override
    public CatalogoTiposComprobante catalogo() {
        return catalogo;
    }

    private static Reader abrirRecurso() {
        InputStream entrada = CatalogoTipoComprobanteArchivoRepository.class.getResourceAsStream(RUTA);
        if (entrada == null) {
            throw new IllegalStateException("Falta el catálogo: " + RUTA);
        }
        return new InputStreamReader(entrada, StandardCharsets.UTF_8);
    }

    private static CatalogoTiposComprobante leer(Reader origen) {
        try (BufferedReader lector = new BufferedReader(origen)) {
            List<TipoComprobante> tipos = lector.lines()
                    .filter(linea -> !linea.isEmpty())
                    .map(CatalogoHelper::deLinea)
                    .toList();
            if (tipos.isEmpty()) {
                throw new IllegalStateException("El catálogo está vacío: " + RUTA);
            }
            return CatalogoHelper.armar(tipos);
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo cargar el catálogo: " + e.getMessage(), e);
        }
    }
}
