package com.memoria.modelo;

import java.io.Serializable;

/**
 * Niveles de dificultad del juego, con el tamano del tablero asociado.
 */
public enum Nivel implements Serializable {

    FACIL("Fácil", 2, 4),
    INTERMEDIO("Intermedio", 4, 4),
    AVANZADO("Avanzado", 4, 6);

    private static final long serialVersionUID = 1L;

    private final String nombreVisible;
    private final int filas;
    private final int columnas;

    Nivel(String nombreVisible, int filas, int columnas) {
        this.nombreVisible = nombreVisible;
        this.filas = filas;
        this.columnas = columnas;
    }

    public String getNombreVisible() {
        return nombreVisible;
    }

    public int getFilas() {
        return filas;
    }

    public int getColumnas() {
        return columnas;
    }

    /** Cantidad total de bloques del tablero. */
    public int getTotalBloques() {
        return filas * columnas;
    }

    /** Cantidad de parejas a encontrar. */
    public int getTotalParejas() {
        return getTotalBloques() / 2;
    }
}
