package com.memoria.persistencia;

import com.memoria.modelo.Bloque;
import com.memoria.modelo.EstadoBloque;
import com.memoria.modelo.EstadoPartida;
import com.memoria.modelo.JuegoMemoria;
import com.memoria.modelo.Nivel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecuperacionPartidaTest {

    @TempDir
    Path directorioTemporal;

    @ParameterizedTest
    @EnumSource(Nivel.class)
    void recuperaEntreIntentosConservandoTodoYCompletaLaPartida(Nivel nivel) throws Exception {
        Path archivo = directorioTemporal.resolve("partida_" + nivel.name() + ".bin");
        GestorPersistencia gestor = new GestorPersistencia(archivo);

        JuegoMemoria original = new JuegoMemoria();
        original.iniciarPartida(nivel);

        // Un intento fallido previo (suma 1 intento y ninguna pareja).
        int[] fallo = buscarNoCoincidentes(original);
        assertNotNull(fallo);
        assertTrue(original.seleccionarBloque(fallo[0], fallo[1]));
        assertTrue(original.seleccionarBloque(fallo[2], fallo[3]));
        assertTrue(original.isParejaFallidaPendiente());
        assertFalse(original.puedeGuardar());
        original.ocultarParejaNoCoincidente();
        assertTrue(original.puedeGuardar());

        // Una pareja encontrada: estado válido para guardar entre intentos.
        int[] par = buscarParejaOculta(original);
        assertNotNull(par);
        assertTrue(original.seleccionarBloque(par[0], par[1]));
        assertTrue(original.seleccionarBloque(par[2], par[3]));
        assertEquals(2, original.getIntentos());
        assertEquals(1, original.getParejasEncontradas());
        assertTrue(original.puedeGuardar());

        // Se guarda el estado en el archivo binario.
        EstadoPartida estadoExportado = original.exportarEstado();
        gestor.guardar(estadoExportado);
        assertTrue(archivo.toFile().isFile());
        assertTrue(archivo.toFile().length() > 0);

        // Se carga desde cero con un gestor y un JuegoMemoria nuevos.
        GestorPersistencia gestorNuevo = new GestorPersistencia(archivo);
        EstadoPartida estadoCargado = gestorNuevo.cargar();
        assertEquals(nivel, estadoCargado.getNivel());
        assertEquals(2, estadoCargado.getIntentos());
        assertEquals(1, estadoCargado.getParejasEncontradas());

        JuegoMemoria recuperado = new JuegoMemoria();
        assertFalse(recuperado.isPartidaActiva());
        recuperado.restaurarEstado(estadoCargado);

        // Se conservan nivel, contadores y posición exacta de cada símbolo y estado.
        assertEquals(nivel, recuperado.getNivel());
        assertEquals(nivel.getFilas(), recuperado.getTablero().length);
        assertEquals(nivel.getColumnas(), recuperado.getTablero()[0].length);
        assertEquals(2, recuperado.getIntentos());
        assertEquals(1, recuperado.getParejasEncontradas());
        assertTrue(recuperado.isPartidaActiva());
        assertFalse(recuperado.estaTerminado());
        assertFalse(recuperado.isParejaFallidaPendiente());
        assertTrue(recuperado.puedeGuardar(),
                "Tras restaurar debe poder guardarse de nuevo sin haber tocado nada");

        int bloquesEmparejados = 0;
        int bloquesOcultos = 0;
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                Bloque bloqueOriginal = original.getBloque(fila, columna);
                Bloque bloqueRecuperado = recuperado.getBloque(fila, columna);

                assertNotNull(bloqueRecuperado);
                assertEquals(fila, bloqueRecuperado.getFila());
                assertEquals(columna, bloqueRecuperado.getColumna());
                assertEquals(bloqueOriginal.getSimbolo(), bloqueRecuperado.getSimbolo(),
                        "El símbolo en (" + fila + ", " + columna + ") debe estar en la misma posición");
                assertEquals(bloqueOriginal.getEstado(), bloqueRecuperado.getEstado(),
                        "El estado en (" + fila + ", " + columna + ") debe conservarse");

                if (bloqueRecuperado.getEstado() == EstadoBloque.EMPAREJADO) {
                    bloquesEmparejados++;
                } else if (bloqueRecuperado.getEstado() == EstadoBloque.OCULTO) {
                    bloquesOcultos++;
                }
            }
        }

        assertEquals(2, bloquesEmparejados, "La pareja encontrada debe seguir visible como EMPAREJADO");
        assertEquals(nivel.getTotalBloques() - 2, bloquesOcultos,
                "El resto de bloques debe quedar OCULTO, ninguno VOLTEADO");

        // La pareja acertada antes de guardar sigue en su sitio y con su estado.
        assertEquals(EstadoBloque.EMPAREJADO, recuperado.getBloque(par[0], par[1]).getEstado());
        assertEquals(EstadoBloque.EMPAREJADO, recuperado.getBloque(par[2], par[3]).getEstado());
        assertEquals(original.getBloque(par[0], par[1]).getSimbolo(),
                recuperado.getBloque(par[0], par[1]).getSimbolo());

        // Se completa la partida recuperada desde el estado restaurado.
        int parejasRestantes = nivel.getTotalParejas() - 1;
        for (int i = 0; i < parejasRestantes; i++) {
            int[] siguiente = buscarParejaOculta(recuperado);
            assertNotNull(siguiente, "Debe quedar una pareja oculta por encontrar");
            assertTrue(recuperado.seleccionarBloque(siguiente[0], siguiente[1]));
            assertTrue(recuperado.seleccionarBloque(siguiente[2], siguiente[3]));
            assertEquals(EstadoBloque.EMPAREJADO,
                    recuperado.getBloque(siguiente[0], siguiente[1]).getEstado());
            assertEquals(EstadoBloque.EMPAREJADO,
                    recuperado.getBloque(siguiente[2], siguiente[3]).getEstado());
        }

        assertTrue(recuperado.estaTerminado());
        assertEquals(nivel.getTotalParejas(), recuperado.getParejasEncontradas());
        assertEquals(2 + parejasRestantes, recuperado.getIntentos(),
                "Los intentos previos se conservan y se suman los nuevos");
        assertFalse(recuperado.puedeGuardar(), "La partida completada ya no se puede guardar");
        assertThrows(IllegalStateException.class, recuperado::exportarEstado);

        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                assertEquals(EstadoBloque.EMPAREJADO,
                        recuperado.getBloque(fila, columna).getEstado());
            }
        }
    }

    @Test
    void restaurarUnEstadoInconsistenteLanzaExcepcionYNoModificaLaPartidaActual() throws Exception {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        int[] par = buscarParejaOculta(juego);
        String simboloAntes = juego.getBloque(par[0], par[1]).getSimbolo();
        String simboloParejaAntes = juego.getBloque(par[2], par[3]).getSimbolo();
        assertTrue(juego.seleccionarBloque(par[0], par[1]));
        assertTrue(juego.seleccionarBloque(par[2], par[3]));

        EstadoPartida invalido = new EstadoPartida(
                Nivel.FACIL,
                new String[][]{{"A", "A", "B", "B"}, {"C", "C", "D", "D"}},
                new EstadoBloque[][]{
                        {EstadoBloque.EMPAREJADO, EstadoBloque.EMPAREJADO,
                                EstadoBloque.OCULTO, EstadoBloque.OCULTO},
                        {EstadoBloque.OCULTO, EstadoBloque.OCULTO,
                                EstadoBloque.OCULTO, EstadoBloque.OCULTO}
                },
                0, 1);

        assertThrows(IllegalArgumentException.class, () -> juego.restaurarEstado(invalido));

        // La partida que estaba en curso permanece intacta.
        assertEquals(Nivel.FACIL, juego.getNivel());
        assertEquals(1, juego.getParejasEncontradas());
        assertEquals(1, juego.getIntentos());
        assertEquals(simboloAntes, juego.getBloque(par[0], par[1]).getSimbolo());
        assertEquals(simboloParejaAntes, juego.getBloque(par[2], par[3]).getSimbolo());
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[0], par[1]).getEstado());
        assertEquals(EstadoBloque.EMPAREJADO, juego.getBloque(par[2], par[3]).getEstado());
        assertTrue(juego.puedeGuardar());
    }

    @Test
    void guardarPartidaSinHaberIniciadoLanzaExcepcionYNoCreaArchivo() throws Exception {
        GestorPersistencia gestor = new GestorPersistencia(directorioTemporal.resolve("sin_partida.bin"));
        JuegoMemoria juego = new JuegoMemoria();

        assertThrows(IllegalStateException.class, juego::exportarEstado);
        assertThrows(PersistenciaException.class, () -> gestor.cargar());
        assertFalse(directorioTemporal.resolve("sin_partida.bin").toFile().exists());
    }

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
}
