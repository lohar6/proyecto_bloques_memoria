package com.memoria.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logica pura del juego de encontrar parejas. No depende de JavaFX.
 */
public class JuegoMemoria {

    /** Simbolos disponibles; los niveles usan tantos como parejas tengan. */
    private static final String[] SIMBOLOS = {
            "★", "♦", "♣", "♠", "▲", "●", "■", "♥", "☀", "✿", "♫", "⚡"
    };

    private Nivel nivel;
    private Bloque[][] tablero;
    private boolean partidaActiva;
    private int intentos;
    private int parejasEncontradas;
    private Bloque primerBloqueSeleccionado;
    private Bloque segundoBloqueSeleccionado;
    private boolean parejaFallidaPendiente;

    /**
     * Inicia una partida nueva con el nivel indicado.
     *
     * @param nivel nivel de dificultad
     * @throws IllegalArgumentException si el nivel es nulo
     */
    public void iniciarPartida(Nivel nivel) {
        if (nivel == null) {
            throw new IllegalArgumentException("El nivel no puede ser nulo");
        }

        this.nivel = nivel;
        this.intentos = 0;
        this.parejasEncontradas = 0;
        this.primerBloqueSeleccionado = null;
        this.segundoBloqueSeleccionado = null;
        this.parejaFallidaPendiente = false;

        int totalParejas = nivel.getTotalParejas();
        List<String> simbolosBarajados = new ArrayList<>(nivel.getTotalBloques());
        for (int i = 0; i < totalParejas; i++) {
            String simbolo = SIMBOLOS[i];
            simbolosBarajados.add(simbolo);
            simbolosBarajados.add(simbolo);
        }
        Collections.shuffle(simbolosBarajados);

        Bloque[][] nuevoTablero = new Bloque[nivel.getFilas()][nivel.getColumnas()];
        int indice = 0;
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                nuevoTablero[fila][columna] =
                        new Bloque(fila, columna, simbolosBarajados.get(indice++));
            }
        }
        this.tablero = nuevoTablero;
        this.partidaActiva = true;
    }

    /**
     * Construye la instantanea serializable de la partida actual.
     *
     * @return el estado actual del juego
     * @throws IllegalStateException si la partida no se puede guardar en este momento
     */
    public EstadoPartida exportarEstado() {
        if (!puedeGuardar()) {
            throw new IllegalStateException(
                    "No se puede guardar la partida en este momento: hay bloques volteados, "
                            + "una pareja pendiente, la partida termino o no esta activa");
        }

        int filas = tablero.length;
        int columnas = tablero[0].length;
        String[][] simbolos = new String[filas][columnas];
        EstadoBloque[][] estados = new EstadoBloque[filas][columnas];
        for (int fila = 0; fila < filas; fila++) {
            for (int columna = 0; columna < columnas; columna++) {
                Bloque bloque = tablero[fila][columna];
                simbolos[fila][columna] = bloque.getSimbolo();
                estados[fila][columna] = bloque.getEstado();
            }
        }
        return new EstadoPartida(nivel, simbolos, estados, parejasEncontradas, intentos);
    }

    /**
     * Restaura una partida a partir de un estado exportado o cargado de disco.
     * Las parejas ya encontradas quedan como EMPAREJADO y el resto como OCULTO,
     * listo para continuar con el siguiente intento.
     *
     * @param estado estado de partida a restaurar
     * @throws IllegalArgumentException si el estado es nulo o inconsistente
     */
    public void restaurarEstado(EstadoPartida estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado de la partida no puede ser nulo");
        }
        Nivel nivelEstado = estado.getNivel();
        if (nivelEstado == null) {
            throw new IllegalArgumentException("El estado de la partida no tiene un nivel valido");
        }

        String[][] simbolos = estado.getSimbolos();
        EstadoBloque[][] estados = estado.getEstados();
        if (simbolos == null || estados == null) {
            throw new IllegalArgumentException("El estado de la partida no contiene el tablero");
        }
        int filas = nivelEstado.getFilas();
        int columnas = nivelEstado.getColumnas();
        if (simbolos.length != filas || estados.length != filas) {
            throw new IllegalArgumentException(
                    "Las dimensiones del tablero no coinciden con el nivel " + nivelEstado.getNombreVisible());
        }

        int bloquesEmparejados = 0;
        for (int fila = 0; fila < filas; fila++) {
            if (simbolos[fila] == null || simbolos[fila].length != columnas
                    || estados[fila] == null || estados[fila].length != columnas) {
                throw new IllegalArgumentException(
                        "Las dimensiones del tablero no coinciden con el nivel "
                                + nivelEstado.getNombreVisible());
            }
            for (int columna = 0; columna < columnas; columna++) {
                if (simbolos[fila][columna] == null || simbolos[fila][columna].isBlank()) {
                    throw new IllegalArgumentException(
                            "El bloque en la posicion (" + fila + ", " + columna + ") no tiene simbolo");
                }
                EstadoBloque estadoBloque = estados[fila][columna];
                if (estadoBloque == null) {
                    throw new IllegalArgumentException(
                            "El bloque en la posicion (" + fila + ", " + columna + ") no tiene estado");
                }
                if (estadoBloque == EstadoBloque.VOLTEADO) {
                    throw new IllegalArgumentException(
                            "No se puede restaurar una partida con bloques volteados pendientes");
                }
                if (estadoBloque == EstadoBloque.EMPAREJADO) {
                    bloquesEmparejados++;
                }
            }
        }
        if (estado.getIntentos() < 0) {
            throw new IllegalArgumentException("El numero de intentos no puede ser negativo");
        }
        if (bloquesEmparejados % 2 != 0
                || estado.getParejasEncontradas() != bloquesEmparejados / 2) {
            throw new IllegalArgumentException(
                    "El numero de parejas encontradas no coincide con los bloques emparejados del tablero");
        }

        Bloque[][] nuevoTablero = new Bloque[filas][columnas];
        for (int fila = 0; fila < filas; fila++) {
            for (int columna = 0; columna < columnas; columna++) {
                EstadoBloque estadoBloque = estados[fila][columna];
                Bloque bloque = new Bloque(fila, columna, simbolos[fila][columna]);
                bloque.setEstado(estadoBloque == EstadoBloque.EMPAREJADO
                        ? EstadoBloque.EMPAREJADO
                        : EstadoBloque.OCULTO);
                nuevoTablero[fila][columna] = bloque;
            }
        }

        this.nivel = nivelEstado;
        this.tablero = nuevoTablero;
        this.intentos = estado.getIntentos();
        this.parejasEncontradas = estado.getParejasEncontradas();
        this.primerBloqueSeleccionado = null;
        this.segundoBloqueSeleccionado = null;
        this.parejaFallidaPendiente = false;
        this.partidaActiva = true;
    }

    /**
     * Selecciona un bloque del tablero.
     *
     * @param fila fila del bloque
     * @param columna columna del bloque
     * @return true si la seleccion fue aceptada; false si se ignoro
     */
    public boolean seleccionarBloque(int fila, int columna) {
        if (!partidaActiva || estaTerminado() || parejaFallidaPendiente) {
            return false;
        }
        if (!esPosicionValida(fila, columna)) {
            return false;
        }

        Bloque bloque = tablero[fila][columna];
        if (bloque.getEstado() != EstadoBloque.OCULTO) {
            return false;
        }

        if (primerBloqueSeleccionado == null) {
            bloque.setEstado(EstadoBloque.VOLTEADO);
            primerBloqueSeleccionado = bloque;
            return true;
        }

        // Segundo bloque del turno (distinto del primero, que ya no esta OCULTO).
        bloque.setEstado(EstadoBloque.VOLTEADO);
        segundoBloqueSeleccionado = bloque;
        intentos++;

        if (primerBloqueSeleccionado.getSimbolo().equals(bloque.getSimbolo())) {
            primerBloqueSeleccionado.setEstado(EstadoBloque.EMPAREJADO);
            bloque.setEstado(EstadoBloque.EMPAREJADO);
            primerBloqueSeleccionado = null;
            segundoBloqueSeleccionado = null;
            parejasEncontradas++;
        } else {
            parejaFallidaPendiente = true;
        }
        return true;
    }

    /**
     * Oculta la pareja no coincidente mostrada temporalmente y desbloquea el tablero.
     * No hace nada si no hay una pareja fallida pendiente.
     */
    public void ocultarParejaNoCoincidente() {
        if (!parejaFallidaPendiente) {
            return;
        }
        if (primerBloqueSeleccionado != null) {
            primerBloqueSeleccionado.setEstado(EstadoBloque.OCULTO);
        }
        if (segundoBloqueSeleccionado != null) {
            segundoBloqueSeleccionado.setEstado(EstadoBloque.OCULTO);
        }
        primerBloqueSeleccionado = null;
        segundoBloqueSeleccionado = null;
        parejaFallidaPendiente = false;
    }

    /** Indica si todas las parejas del nivel ya fueron encontradas. */
    public boolean estaTerminado() {
        return nivel != null && parejasEncontradas == nivel.getTotalParejas();
    }

    /**
     * Indica si la partida puede guardarse: debe estar en curso, no terminada,
     * sin bloques volteados y sin una pareja fallida pendiente de ocultar.
     */
    public boolean puedeGuardar() {
        if (!partidaActiva || estaTerminado() || parejaFallidaPendiente) {
            return false;
        }
        for (int fila = 0; fila < tablero.length; fila++) {
            for (int columna = 0; columna < tablero[fila].length; columna++) {
                if (tablero[fila][columna].getEstado() == EstadoBloque.VOLTEADO) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Indica si hay un bloqueo activo esperando ocultar una pareja fallida. */
    public boolean isParejaFallidaPendiente() {
        return parejaFallidaPendiente;
    }

    public boolean isPartidaActiva() {
        return partidaActiva;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public int getIntentos() {
        return intentos;
    }

    public int getParejasEncontradas() {
        return parejasEncontradas;
    }

    /** Devuelve el bloque en la posicion indicada, o null si no existe o no hay partida. */
    public Bloque getBloque(int fila, int columna) {
        if (!esPosicionValida(fila, columna)) {
            return null;
        }
        return tablero[fila][columna];
    }

    /** Devuelve una copia del tablero (arreglo de filas) para recorrerlo en la vista. */
    public Bloque[][] getTablero() {
        if (tablero == null) {
            return new Bloque[0][0];
        }
        Bloque[][] copia = new Bloque[tablero.length][];
        for (int fila = 0; fila < tablero.length; fila++) {
            copia[fila] = tablero[fila].clone();
        }
        return copia;
    }

    private boolean esPosicionValida(int fila, int columna) {
        return tablero != null
                && fila >= 0 && fila < tablero.length
                && columna >= 0 && columna < tablero[fila].length;
    }
}
