package com.proyecto.Coinciliador.service;

import com.proyecto.Coinciliador.model.ResultadoReconocimiento;

/** Reconoce el tipo de comprobante a partir del valor que trae un archivo (RF-3 a RF-11). */
public interface ITipoComprobanteService {

    /** Nunca devuelve nulo; un valor nulo se trata como vacío. */
    ResultadoReconocimiento reconocer(String valor);
}
