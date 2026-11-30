package com.proyecto.Coinciliador.model;

/** Resultado de reconocer un valor de tipo: el tipo, o el valor original sin cambios (RF-11). */
public sealed interface ResultadoReconocimiento {
    record Reconocido(TipoComprobante tipo) implements ResultadoReconocimiento {}
    record NoReconocido(String valorOriginal) implements ResultadoReconocimiento {}
}
