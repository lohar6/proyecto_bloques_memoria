package com.memoria.modelo;

import java.io.Serializable;

/**
 * Representa una celda del tablero con su posicion, simbolo y estado.
 */
public class Bloque implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int fila;
    private final int columna;
    private final String simbolo;
    private EstadoBloque estado;

    public Bloque(int fila, int columna, String simbolo) {
        this.fila = fila;
        this.columna = columna;
        this.simbolo = simbolo;
        this.estado = EstadoBloque.OCULTO;
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    public String getSimbolo() {
        return simbolo;
    }

    public EstadoBloque getEstado() {
        return estado;
    }

    public void setEstado(EstadoBloque estado) {
        this.estado = estado;
    }
}
