package com.memoria.modelo;

import java.io.Serializable;

/**
 * Estado visual y logico de un bloque del tablero.
 */
public enum EstadoBloque implements Serializable {

    OCULTO,
    VOLTEADO,
    EMPAREJADO;

    private static final long serialVersionUID = 1L;
}
