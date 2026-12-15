package com.memoria.modelo;

import java.io.Serializable;

/**
 * Instantanea serializable de una partida en curso: nivel, distribucion exacta
 * de simbolos y estados por posicion, parejas encontradas e intentos.
 */
public class EstadoPartida implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Nivel nivel;
    private final String[][] simbolos;
    private final EstadoBloque[][] estados;
    private final int parejasEncontradas;
    private final int intentos;

    public EstadoPartida(Nivel nivel, String[][] simbolos, EstadoBloque[][] estados,
                         int parejasEncontradas, int intentos) {
        this.nivel = nivel;
        this.simbolos = copiarSimbolos(simbolos);
        this.estados = copiarEstados(estados);
        this.parejasEncontradas = parejasEncontradas;
        this.intentos = intentos;
    }

    public Nivel getNivel() {
        return nivel;
    }

    /** Devuelve una copia de la matriz de simbolos (filas x columnas). */
    public String[][] getSimbolos() {
        return copiarSimbolos(simbolos);
    }

    /** Devuelve una copia de la matriz de estados (filas x columnas). */
    public EstadoBloque[][] getEstados() {
        return copiarEstados(estados);
    }

    public int getParejasEncontradas() {
        return parejasEncontradas;
    }

    public int getIntentos() {
        return intentos;
    }

    private static String[][] copiarSimbolos(String[][] origen) {
        if (origen == null) {
            return null;
        }
        String[][] copia = new String[origen.length][];
        for (int i = 0; i < origen.length; i++) {
            copia[i] = origen[i] == null ? null : origen[i].clone();
        }
        return copia;
    }

    private static EstadoBloque[][] copiarEstados(EstadoBloque[][] origen) {
        if (origen == null) {
            return null;
        }
        EstadoBloque[][] copia = new EstadoBloque[origen.length][];
        for (int i = 0; i < origen.length; i++) {
            copia[i] = origen[i] == null ? null : origen[i].clone();
        }
        return copia;
    }
}
