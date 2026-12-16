package com.memoria.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JuegoMemoriaTest {

    // ------------------------------------------------------------------
    // Estado inicial y entradas inválidas
    // ------------------------------------------------------------------

    @Test
    void sinPartidaIniciadaNoSePuedeJugarNiGuardar() {
        JuegoMemoria juego = new JuegoMemoria();

        assertFalse(juego.isPartidaActiva());
        assertFalse(juego.estaTerminado());
        assertFalse(juego.puedeGuardar());
        assertFalse(juego.seleccionarBloque(0, 0));
        assertNull(juego.getBloque(0, 0));
        assertThrows(IllegalStateException.class, juego::exportarEstado);
    }

    @Test
    void iniciarPartidaConNivelNuloLanzaExcepcion() {
        JuegoMemoria juego = new JuegoMemoria();
        assertThrows(IllegalArgumentException.class, () -> juego.iniciarPartida(null));
        assertFalse(juego.isPartidaActiva());
    }

    @Test
    void seleccionarPosicionesInvalidasSeIgnoraSinSumarIntentos() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);

        assertFalse(juego.seleccionarBloque(-1, 0));
        assertFalse(juego.seleccionarBloque(0, -1));
        assertFalse(juego.seleccionarBloque(Nivel.FACIL.getFilas(), 0));
        assertFalse(juego.seleccionarBloque(0, Nivel.FACIL.getColumnas()));

        assertEquals(0, juego.getIntentos());
        assertFalse(juego.isParejaFallidaPendiente());
        assertTrue(juego.puedeGuardar());
    }

    // ------------------------------------------------------------------
    // Reglas de turno
    // ------------------------------------------------------------------

    @Test
    void dosBloquesIgualesQuedanEmparejadosYPermiteContinuarDeInmediato() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] par = buscarParejaOculta(juego);
        assertNotNull(par);

        // Primer bloque del turno: se voltea y espera al segundo.
        assertTrue(juego.seleccionarBloque(par[0], par[1]));
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(par[0], par[1]).getEstado());
        assertEquals(0, juego.getIntentos());
        assertEquals(0, juego.getParejasEncontradas());
        assertFalse(juego.isParejaFallidaPendiente());
        assertFalse(juego.puedeGuardar(), "Con un bloque volteado no se puede guardar");

        // Segundo bloque con el mismo símbolo: pareja encontrada.
        assertTrue(juego.seleccionarBloque(par[2], par[3]));
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[0], par[1]).getEstado());
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[2], par[3]).getEstado());
        assertEquals(1, juego.getIntentos());
        assertEquals(1, juego.getParejasEncontradas());
        assertFalse(juego.isParejaFallidaPendiente());
        assertTrue(juego.puedeGuardar());

        // Se puede iniciar el siguiente turno inmediatamente con otro bloque oculto.
        int[] siguientePar = buscarParejaOculta(juego);
        assertNotNull(siguientePar);
        assertTrue(juego.seleccionarBloque(siguientePar[0], siguientePar[1]));
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(siguientePar[0], siguientePar[1]).getEstado());
        assertEquals(1, juego.getIntentos(), "Voltear el primer bloque del nuevo turno no suma intento");
        assertEquals(1, juego.getParejasEncontradas());
    }

    @Test
    void dosBloquesDistintosNoSeEmparejanYVuelvenAOcultoTrasLaPausa() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] distinto = buscarNoCoincidentes(juego);
        assertNotNull(distinto);

        assertTrue(juego.seleccionarBloque(distinto[0], distinto[1]));
        assertTrue(juego.seleccionarBloque(distinto[2], distinto[3]));

        // Ambos quedan visibles temporalmente y el tablero queda bloqueado.
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(distinto[0], distinto[1]).getEstado());
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(distinto[2], distinto[3]).getEstado());
        assertEquals(1, juego.getIntentos());
        assertEquals(0, juego.getParejasEncontradas());
        assertTrue(juego.isParejaFallidaPendiente());
        assertFalse(juego.puedeGuardar());

        // La interfaz llama tras el segundo: se ocultan ambos y se desbloquea.
        juego.ocultarParejaNoCoincidente();
        assertEquals(EstadoBloque.OCULTO, juego.getBloque(distinto[0], distinto[1]).getEstado());
        assertEquals(EstadoBloque.OCULTO, juego.getBloque(distinto[2], distinto[3]).getEstado());
        assertFalse(juego.isParejaFallidaPendiente());
        assertEquals(1, juego.getIntentos(), "Ocultar la pareja fallida no suma intentos");
        assertEquals(0, juego.getParejasEncontradas());
        assertTrue(juego.puedeGuardar());

        // El tablero sigue siendo jugable.
        assertTrue(juego.seleccionarBloque(distinto[0], distinto[1]));
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(distinto[0], distinto[1]).getEstado());
    }

    @Test
    void ocultarParejaNoCoincidenteSinBloqueoNoTieneEfecto() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] par = buscarParejaOculta(juego);
        assertNotNull(par);

        assertTrue(juego.seleccionarBloque(par[0], par[1]));
        juego.ocultarParejaNoCoincidente();

        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(par[0], par[1]).getEstado(),
                "Sin una pareja fallida pendiente no debe ocultarse el bloque volteado");
        assertFalse(juego.puedeGuardar());
    }

    @Test
    void clicRepetidoSobreElMismoBloqueNoSumaIntento() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] par = buscarParejaOculta(juego);
        assertNotNull(par);

        assertTrue(juego.seleccionarBloque(par[0], par[1]));
        assertFalse(juego.seleccionarBloque(par[0], par[1]),
                "El mismo bloque no puede elegirse dos veces en el turno");
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(par[0], par[1]).getEstado());
        assertEquals(0, juego.getIntentos());
        assertFalse(juego.isParejaFallidaPendiente());

        // El primer bloque sigue siendo el primero del turno: al acertar el par se empareja.
        assertTrue(juego.seleccionarBloque(par[2], par[3]));
        assertEquals(1, juego.getIntentos());
        assertEquals(1, juego.getParejasEncontradas());
    }

    @Test
    void clicSobreBloqueEmparejadoNoSumaIntento() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] par = buscarParejaOculta(juego);
        assertNotNull(par);

        assertTrue(juego.seleccionarBloque(par[0], par[1]));
        assertTrue(juego.seleccionarBloque(par[2], par[3]));
        assertEquals(1, juego.getIntentos());
        assertEquals(1, juego.getParejasEncontradas());

        assertFalse(juego.seleccionarBloque(par[0], par[1]));
        assertFalse(juego.seleccionarBloque(par[2], par[3]));
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[0], par[1]).getEstado());
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[2], par[3]).getEstado());
        assertEquals(1, juego.getIntentos());
        assertEquals(1, juego.getParejasEncontradas());
        assertFalse(juego.isParejaFallidaPendiente());

        // Un bloque emparejado no interfiere con el siguiente turno.
        int[] siguientePar = buscarParejaOculta(juego);
        assertNotNull(siguientePar);
        assertTrue(juego.seleccionarBloque(siguientePar[0], siguientePar[1]));
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(siguientePar[0], siguientePar[1]).getEstado());
        assertEquals(1, juego.getIntentos());
    }

    @Test
    void clicDuranteElBloqueoDePausaSeIgnora() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] fallo = buscarNoCoincidentes(juego);
        assertNotNull(fallo);

        assertTrue(juego.seleccionarBloque(fallo[0], fallo[1]));
        assertTrue(juego.seleccionarBloque(fallo[2], fallo[3]));
        assertTrue(juego.isParejaFallidaPendiente());
        assertEquals(1, juego.getIntentos());

        int[] tercero = buscarBloqueOculto(juego);
        assertNotNull(tercero);

        // Mientras el bloqueo está activo cualquier selección se ignora.
        assertFalse(juego.seleccionarBloque(tercero[0], tercero[1]));
        assertFalse(juego.seleccionarBloque(fallo[0], fallo[1]));
        assertFalse(juego.seleccionarBloque(fallo[2], fallo[3]));

        assertEquals(EstadoBloque.OCULTO, juego.getBloque(tercero[0], tercero[1]).getEstado());
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(fallo[0], fallo[1]).getEstado());
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(fallo[2], fallo[3]).getEstado());
        assertEquals(1, juego.getIntentos(), "Los clics ignorados no suman intentos");
        assertTrue(juego.isParejaFallidaPendiente());
        assertFalse(juego.puedeGuardar());

        // Al desbloquear, el tercer bloque vuelve a responder.
        juego.ocultarParejaNoCoincidente();
        assertFalse(juego.isParejaFallidaPendiente());
        assertTrue(juego.seleccionarBloque(tercero[0], tercero[1]));
        assertEquals(EstadoBloque.VOLTEADO, juego.getBloque(tercero[0], tercero[1]).getEstado());
        assertEquals(1, juego.getIntentos());
    }

    @Test
    void laPartidaDetectaSuFinalizacionYRechazaAccionesPosteriores() {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int totalParejas = Nivel.FACIL.getTotalParejas();

        for (int completadas = 1; completadas <= totalParejas; completadas++) {
            assertFalse(juego.estaTerminado());
            int[] par = buscarParejaOculta(juego);
            assertNotNull(par);
            assertTrue(juego.seleccionarBloque(par[0], par[1]));
            assertTrue(juego.seleccionarBloque(par[2], par[3]));
            assertEquals(completadas == totalParejas, juego.estaTerminado());
        }

        assertTrue(juego.estaTerminado());
        assertTrue(juego.isPartidaActiva());
        assertEquals(4, juego.getParejasEncontradas());
        assertEquals(4, juego.getIntentos());
        assertFalse(juego.puedeGuardar(), "Una partida terminada no puede guardarse");
        assertThrows(IllegalStateException.class, juego::exportarEstado);

        // Cualquier selección posterior se ignora y no altera los contadores.
        assertFalse(juego.seleccionarBloque(0, 0));
        assertFalse(juego.seleccionarBloque(1, 3));
        assertEquals(4, juego.getIntentos());
        assertEquals(4, juego.getParejasEncontradas());

        juego.ocultarParejaNoCoincidente();
        assertTrue(juego.estaTerminado());
        assertEquals(4, juego.getIntentos());

        for (int fila = 0; fila < Nivel.FACIL.getFilas(); fila++) {
            for (int columna = 0; columna < Nivel.FACIL.getColumnas(); columna++) {
                assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(fila, columna).getEstado());
            }
        }
    }

    // ------------------------------------------------------------------
    // Utilidades de prueba
    // ------------------------------------------------------------------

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

    /** Devuelve {fila1, columna1, fila2, columna2} de dos bloques ocultos con símbolos distintos. */
    private static int[] buscarNoCoincidentes(JuegoMemoria juego) {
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
                                && !primero.getSimbolo().equals(segundo.getSimbolo())) {
                            return new int[]{fila, columna, fila2, columna2};
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Devuelve {fila, columna} del primer bloque oculto, o null si no hay. */
    private static int[] buscarBloqueOculto(JuegoMemoria juego) {
        Nivel nivel = juego.getNivel();
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                if (juego.getBloque(fila, columna).getEstado() == EstadoBloque.OCULTO) {
                    return new int[]{fila, columna};
                }
            }
        }
        return null;
    }
}
