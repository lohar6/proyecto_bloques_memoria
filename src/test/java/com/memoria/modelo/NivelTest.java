package com.memoria.modelo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NivelTest {

    @ParameterizedTest
    @CsvSource({
            "FACIL, Fácil, 2, 4, 8, 4",
            "INTERMEDIO, Intermedio, 4, 4, 16, 8",
            "AVANZADO, Avanzado, 4, 6, 24, 12"
    })
    void propiedadesDelNivelSonCorrectas(Nivel nivel, String nombreVisible, int filas,
                                         int columnas, int totalBloques, int totalParejas) {
        assertEquals(nombreVisible, nivel.getNombreVisible());
        assertEquals(filas, nivel.getFilas());
        assertEquals(columnas, nivel.getColumnas());
        assertEquals(totalBloques, nivel.getTotalBloques());
        assertEquals(totalParejas, nivel.getTotalParejas());
    }

    @ParameterizedTest
    @EnumSource(Nivel.class)
    void tableroSeCreaConLasDimensionesYSimbolosDuplicados(Nivel nivel) {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(nivel);

        Bloque[][] tablero = juego.getTablero();
        assertEquals(nivel.getFilas(), tablero.length, "Número de filas");

        Map<String, Integer> apariciones = new HashMap<>();
        for (int fila = 0; fila < tablero.length; fila++) {
            assertEquals(nivel.getColumnas(), tablero[fila].length,
                    "Número de columnas de la fila " + fila);
            for (int columna = 0; columna < tablero[fila].length; columna++) {
                Bloque bloque = tablero[fila][columna];
                assertNotNull(bloque, "El bloque no debe ser nulo");
                assertEquals(fila, bloque.getFila());
                assertEquals(columna, bloque.getColumna());
                assertEquals(EstadoBloque.OCULTO, bloque.getEstado(),
                        "Todos los bloques deben iniciar ocultos");
                apariciones.merge(bloque.getSimbolo(), 1, Integer::sum);
            }
        }

        assertEquals(nivel.getTotalParejas(), apariciones.size(),
                "Cada pareja debe usar un símbolo distinto");
        for (Map.Entry<String, Integer> entrada : apariciones.entrySet()) {
            assertEquals(2, entrada.getValue(),
                    "El símbolo " + entrada.getKey() + " debe aparecer exactamente 2 veces");
        }

        assertEquals(0, juego.getIntentos());
        assertEquals(0, juego.getParejasEncontradas());
        assertTrue(juego.isPartidaActiva());
        assertFalse(juego.estaTerminado());
        assertTrue(juego.puedeGuardar());
    }

    @ParameterizedTest
    @EnumSource(Nivel.class)
    void cadaTableroSePuedeCompletar(Nivel nivel) {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(nivel);

        int parejasCompletadas = 0;
        int iteraciones = 0;
        while (!juego.estaTerminado()) {
            assertTrue(++iteraciones <= nivel.getTotalParejas(),
                    "El bucle de juego debería terminar en " + nivel.getTotalParejas() + " parejas");

            int[] par = buscarParejaOculta(juego);
            assertNotNull(par, "Debe quedar alguna pareja oculta mientras la partida no termina");

            assertTrue(juego.seleccionarBloque(par[0], par[1]));
            assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(par[0], par[1]).getEstado());
            assertFalse(juego.puedeGuardar(), "No se puede guardar con un bloque volteado");

            assertTrue(juego.seleccionarBloque(par[2], par[3]));

            assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[0], par[1]).getEstado());
            assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[2], par[3]).getEstado());

            parejasCompletadas++;
            assertEquals(parejasCompletadas, juego.getParejasEncontradas());
            assertEquals(parejasCompletadas, juego.getIntentos(),
                    "Cada pareja acertada suma exactamente un intento");
            assertEquals(parejasCompletadas == nivel.getTotalParejas(), juego.estaTerminado());

            if (!juego.estaTerminado()) {
                assertTrue(juego.puedeGuardar(), "Entre intentos la partida debe poder guardarse");
            } else {
                assertFalse(juego.puedeGuardar(), "Una partida terminada no debe poder guardarse");
            }
        }

        assertEquals(nivel.getTotalParejas(), juego.getParejasEncontradas());
        assertEquals(nivel.getTotalParejas(), juego.getIntentos());
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(fila, columna).getEstado());
            }
        }
        assertFalse(juego.seleccionarBloque(0, 0));
        assertEquals(nivel.getTotalParejas(), juego.getIntentos());
    }

    @Test
    void existenDoceSimbolosDistintosDisponiblesParaElNivelAvanzado() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.AVANZADO);

        Map<String, Integer> apariciones = new HashMap<>();
        Bloque[][] tablero = juego.getTablero();
        for (Bloque[] fila : tablero) {
            for (Bloque bloque : fila) {
                apariciones.merge(bloque.getSimbolo(), 1, Integer::sum);
            }
        }
        assertEquals(Nivel.AVANZADO.getTotalParejas(), apariciones.size());
        assertTrue(apariciones.values().stream().allMatch(cantidad -> cantidad == 2));
    }

    /** Devuelve {fila1, columna1, fila2, columna2} de una pareja oculta, o null si no hay. */
    private static int[] buscarParejaOculta(JuegoMemoria juego) {
        Nivel nivel = juego.getNivel();
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                Bloque primero = juego.getBloque(fila, columna);
                if (primero.getEstado() != EstadoBloque.OCULTO) {
                    continue;
                }
                for (int fila2 = 0; fila2 < nivel.getFilas(); fila2++) {
                    for (int columna2 = 0; columna2 < nivel.getColumnas(); columna2++) {
                        Bloque segundo = juego.getBloque(fila2, columna2);
                        if (primero != segundo
                                && segundo.getEstado() == EstadoBloque.OCULTO
                                && primero.getSimbolo().equals(segundo.getSimbolo())) {
                            return new int[]{fila, columna, fila2, columna2};
                        }
                    }
                }
            }
        }
        return null;
    }
}
