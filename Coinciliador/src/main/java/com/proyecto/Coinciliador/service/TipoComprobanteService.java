package com.proyecto.Coinciliador.service;

import com.proyecto.Coinciliador.helper.NormalizacionHelper;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.NoReconocido;
import com.proyecto.Coinciliador.model.ResultadoReconocimiento.Reconocido;
import com.proyecto.Coinciliador.repository.ICatalogoTipoComprobanteRepository;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Reconoce tipos de comprobante contra el catálogo. No registra ni expone el valor recibido (RNF-3). */
@Service
@RequiredArgsConstructor
public class TipoComprobanteService implements ITipoComprobanteService {

    private static final int LARGO_MAXIMO = 100;
    private static final Pattern SOLO_DIGITOS = Pattern.compile("[0-9]+");

    private final ICatalogoTipoComprobanteRepository repositorio;

    @Override
    public ResultadoReconocimiento reconocer(String valor) {
        String original = valor == null ? "" : valor;
        if (original.codePointCount(0, original.length()) > LARGO_MAXIMO) {
            return new NoReconocido(original);
        }
        String recortado = NormalizacionHelper.recortar(original);
        if (SOLO_DIGITOS.matcher(recortado).matches()) {
            return porCodigo(recortado, original);
        }
        return new NoReconocido(original);
    }

    private ResultadoReconocimiento porCodigo(String codigo, String original) {
        return repositorio.catalogo().buscarCodigo(sinCeros(codigo))
                .<ResultadoReconocimiento>map(Reconocido::new)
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
