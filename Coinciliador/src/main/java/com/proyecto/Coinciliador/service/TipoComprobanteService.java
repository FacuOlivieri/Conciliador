package com.proyecto.Coinciliador.service;

import com.proyecto.Coinciliador.helper.NormalizacionHelper;
import com.proyecto.Coinciliador.model.CatalogoTiposComprobante;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.NoReconocido;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.Reconocido;
import com.proyecto.Coinciliador.model.TipoComprobante;
import com.proyecto.Coinciliador.repository.ICatalogoTipoComprobanteRepository;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Reconoce tipos de comprobante contra el catálogo. No registra ni expone el valor recibido (RNF-3). */
@Service
@RequiredArgsConstructor
public class TipoComprobanteService implements ITipoComprobanteService {

    private static final int LARGO_MAXIMO = 100;
    private static final Pattern SOLO_DIGITOS = Pattern.compile("[0-9]+");

    /** (?U): {@code \s} incluye el espacio duro. (?s): el texto puede traer saltos de línea. */
    private static final Pattern CODIGO_Y_TEXTO = Pattern.compile("(?sU)([0-9]+)\\s*[-–—]\\s*(.+)");

    private final ICatalogoTipoComprobanteRepository repositorio;

    @Override
    public ResultadoReconocimiento reconocer(String valor) {
        String original = valor == null ? "" : valor;
        if (original.codePointCount(0, original.length()) > LARGO_MAXIMO) {
            return new NoReconocido(original);
        }
        return segunSuForma(NormalizacionHelper.recortar(original), original);
    }

    private ResultadoReconocimiento segunSuForma(String recortado, String original) {
        if (SOLO_DIGITOS.matcher(recortado).matches()) {
            return porCodigo(recortado, original);
        }
        Matcher partes = CODIGO_Y_TEXTO.matcher(recortado);
        if (partes.matches()) {
            return porCodigoYTexto(partes.group(1), partes.group(2), original);
        }
        return porNombreOAbreviatura(original);
    }

    private ResultadoReconocimiento porCodigo(String codigo, String original) {
        return resultado(repositorio.catalogo().buscarCodigo(sinCeros(codigo)), original);
    }

    /** El texto tiene que ser el nombre o una abreviatura del mismo tipo que el código (RF-4, RF-7). */
    private ResultadoReconocimiento porCodigoYTexto(String codigo, String texto, String original) {
        CatalogoTiposComprobante catalogo = repositorio.catalogo();
        List<TipoComprobante> delTexto = catalogo.buscarForma(NormalizacionHelper.normalizar(texto));
        return resultado(catalogo.buscarCodigo(sinCeros(codigo)).filter(delTexto::contains), original);
    }

    /**
     * Solo vale una forma de un único tipo (RF-5): ninguna (RF-8) o varias (RF-9) no se reconocen.
     * La forma vacía (RF-10) no está en el índice, porque RF-2 exige letras en nombres y abreviaturas.
     */
    private ResultadoReconocimiento porNombreOAbreviatura(String original) {
        List<TipoComprobante> candidatos =
                repositorio.catalogo().buscarForma(NormalizacionHelper.normalizar(original));
        Optional<TipoComprobante> unico = candidatos.stream().findFirst().filter(tipo -> candidatos.size() == 1);
        return resultado(unico, original);
    }

    private static ResultadoReconocimiento resultado(Optional<TipoComprobante> tipo, String original) {
        return tipo.<ResultadoReconocimiento>map(Reconocido::new)
                .orElseGet(() -> new NoReconocido(original));
    }

    /** Como lo indexa el catálogo. Sigue siendo texto: 100 dígitos no entran en un número (plan D4). */
    private static String sinCeros(String codigo) {
        while (codigo.length() > 1 && codigo.startsWith("0")) {
            codigo = codigo.substring(1);
        }
        return codigo;
    }
}
