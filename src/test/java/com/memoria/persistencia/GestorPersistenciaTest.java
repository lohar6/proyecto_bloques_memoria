package com.memoria.persistencia;

import com.memoria.modelo.Bloque;
import com.memoria.modelo.EstadoBloque;
import com.memoria.modelo.EstadoPartida;
import com.memoria.modelo.JuegoMemoria;
import com.memoria.modelo.Nivel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestorPersistenciaTest {

    @TempDir
    Path directorioTemporal;

    private Path archivo;
    private GestorPersistencia gestor;

    @BeforeEach
    void preparar() {
        archivo = directorioTemporal.resolve("partida_guardada.bin");
        gestor = new GestorPersistencia(archivo);
    }

    @Test
    void elArchivoPorDefectoEsPartidaGuardadaBin() {
        assertEquals("partida_guardada.bin", GestorPersistencia.NOMBRE_ARCHIVO);
        assertEquals(Paths.get("partida_guardada.bin"), new GestorPersistencia().getRutaArchivo());
    }

    // ------------------------------------------------------------------
    // Archivos problemáticos
    // ------------------------------------------------------------------

    @Test
    void cargarSinArchivoLanzaExcepcionConElMensajeExacto() {
        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.cargar());

        assertEquals("No hay una partida guardada", excepcion.getMessage());
        assertFalse(Files.exists(archivo), "No debe crearse ningún archivo al intentar cargar");
    }

    @Test
    void cargarArchivoCorruptoBinarioLanzaPersistenciaException() throws Exception {
        Files.write(archivo, new byte[]{0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09});

        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.cargar());

        assertNotNull(excepcion.getMessage());
        assertFalse(excepcion.getMessage().isBlank());
        // El archivo corrupto no inutiliza el gestor: se puede sobrescribir con una partida válida.
        assertSePuedeGuardarYCargarUnaPartidaValida(gestor);
    }

    @Test
    void cargarArchivoVacioLanzaPersistenciaException() throws IOException {
        Files.createFile(archivo);

        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.cargar());

        assertNotNull(excepcion.getMessage());
        assertFalse(excepcion.getMessage().isBlank());
        assertEquals(0, Files.size(archivo), "La carga fallida no debe modificar el archivo");
    }

    @Test
    void cargarArchivoConBasuraDeTextoPlanoLanzaPersistenciaException() throws Exception {
        Files.writeString(archivo, "esto no es una partida serializada en binario");

        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.cargar());

        assertNotNull(excepcion.getMessage());
        assertFalse(excepcion.getMessage().isBlank());
        assertSePuedeGuardarYCargarUnaPartidaValida(gestor);
    }

    @Test
    void cargarObjetoDeTipoInvalidoLanzaPersistenciaException() throws Exception {
        // Se serializa un objeto válido de Java, pero que no es un EstadoPartida.
        try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(archivo))) {
            salida.writeObject("esto no es una partida");
        }

        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.cargar());

        assertNotNull(excepcion.getMessage());
        assertTrue(excepcion.getMessage().toLowerCase().contains("partida"),
                "El mensaje debe explicar que el archivo no contiene una partida válida: "
                        + excepcion.getMessage());
        assertSePuedeGuardarYCargarUnaPartidaValida(gestor);
    }

    @Test
    void cargarOtroTipoSerializableLanzaPersistenciaException() throws IOException {
        try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(archivo))) {
            salida.writeObject(new int[]{1, 2, 3, 4});
        }

        assertThrows(PersistenciaException.class, () -> gestor.cargar());
    }

    @Test
    void cargarEstadoConDatosInconsistentesLanzaPersistenciaException() throws Exception {
        String[][] simbolos = {
                {"A", "A", "B", "B"},
                {"C", "C", "D", "D"}
        };
        EstadoBloque[][] todosOcultos = {
                {EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO},
                {EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO}
        };
        EstadoBloque[][] dosEmparejados = {
                {EstadoBloque.EMPAREJADO, EstadoBloque.EMPAREJADO, EstadoBloque.OCULTO, EstadoBloque.OCULTO},
                {EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO}
        };
        EstadoBloque[][] conVolteado = {
                {EstadoBloque.VOLTEADO, EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO},
                {EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO, EstadoBloque.OCULTO}
        };

        EstadoPartida[] estadosInvalidos = {
                // Parejas encontradas no coincide con los bloques EMPAREJADO.
                new EstadoPartida(Nivel.FACIL, simbolos, dosEmparejados, 0, 1),
                new EstadoPartida(Nivel.FACIL, simbolos, todosOcultos, 1, 1),
                // Bloque en estado VOLTEADO.
                new EstadoPartida(Nivel.FACIL, simbolos, conVolteado, 0, 0),
                // Intentos negativos.
                new EstadoPartida(Nivel.FACIL, simbolos, todosOcultos, 0, -1),
                // Nivel nulo.
                new EstadoPartida(null, simbolos, todosOcultos, 0, 0),
                // Dimensiones que no corresponden al nivel.
                new EstadoPartida(Nivel.FACIL, new String[3][4], todosOcultos, 0, 0),
                new EstadoPartida(Nivel.INTERMEDIO, simbolos, todosOcultos, 0, 0),
                // Filas nulas o con longitud incorrecta.
                new EstadoPartida(Nivel.FACIL, new String[][]{null, simbolos[1]}, todosOcultos, 0, 0),
                new EstadoPartida(Nivel.FACIL, simbolos, new EstadoBloque[][]{null, todosOcultos[1]}, 0, 0),
                new EstadoPartida(Nivel.FACIL,
                        new String[][]{{"A", "A", "B"}, {"C", "C", "D", "D"}}, todosOcultos, 0, 0),
                // Símbolo nulo.
                new EstadoPartida(Nivel.FACIL,
                        new String[][]{{null, "A", "B", "B"}, {"C", "C", "D", "D"}}, todosOcultos, 0, 0)
        };

        for (EstadoPartida invalido : estadosInvalidos) {
            escribirDirectamente(invalido);

            PersistenciaException excepcion =
                    assertThrows(PersistenciaException.class, () -> gestor.cargar(),
                            "Debe rechazarse el estado inconsistente: " + describir(invalido));

            assertNotNull(excepcion.getMessage());
            assertFalse(excepcion.getMessage().isBlank());
        }

        // Tras todos los intentos fallidos el gestor sigue siendo utilizable.
        assertSePuedeGuardarYCargarUnaPartidaValida(gestor);
    }

    @Test
    void guardarEstadoInvalidoLanzaPersistenciaExceptionYNoEscribeArchivo() {
        PersistenciaException excepcion =
                assertThrows(PersistenciaException.class, () -> gestor.guardar(null));
        assertNotNull(excepcion.getMessage());
        assertFalse(Files.exists(archivo));

        EstadoPartida inconsistente = new EstadoPartida(
                Nivel.FACIL,
                new String[][]{{"A", "A", "B", "B"}, {"C", "C", "D", "D"}},
                new EstadoBloque[][]{
                        {EstadoBloque.EMPAREJADO, EstadoBloque.EMPAREJADO,
                                EstadoBloque.OCULTO, EstadoBloque.OCULTO},
                        {EstadoBloque.OCULTO, EstadoBloque.OCULTO,
                                EstadoBloque.OCULTO, EstadoBloque.OCULTO}
                },
                0, 0);

        assertThrows(PersistenciaException.class, () -> gestor.guardar(inconsistente));
        assertFalse(Files.exists(archivo), "Un guardado inválido no debe dejar archivos escritos");
    }

    @Test
    void guardarReemplazaElArchivoAnteriorEnCadaGuardadoExitoso() throws Exception {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.INTERMEDIO);

        // Primera pareja encontrada: se guarda.
        int[] primerPar = buscarParejaOculta(juego);
        assertNotNull(primerPar);
        assertTrue(juego.seleccionarBloque(primerPar[0], primerPar[1]));
        assertTrue(juego.seleccionarBloque(primerPar[2], primerPar[3]));
        assertEquals(1, juego.getParejasEncontradas());
        gestor.guardar(juego.exportarEstado());

        // Segunda pareja encontrada: se vuelve a guardar sobre el mismo archivo.
        int[] segundoPar = buscarParejaOculta(juego);
        assertNotNull(segundoPar);
        assertTrue(juego.seleccionarBloque(segundoPar[0], segundoPar[1]));
        assertTrue(juego.seleccionarBloque(segundoPar[2], segundoPar[3]));
        assertEquals(2, juego.getParejasEncontradas());
        gestor.guardar(juego.exportarEstado());

        EstadoPartida cargado = new GestorPersistencia(archivo).cargar();
        assertEquals(Nivel.INTERMEDIO, cargado.getNivel());
        assertEquals(2, cargado.getParejasEncontradas(),
                "Debe prevalecer la última partida guardada, no la anterior");
        assertEquals(2, cargado.getIntentos());

        // Solo debe quedar el archivo binario final, sin temporales residuales.
        try (Stream<Path> contenido = Files.list(directorioTemporal)) {
            assertEquals(1, contenido.count(), "No deben quedar archivos temporales tras guardar");
        }
    }

    // ------------------------------------------------------------------
    // Utilidades de prueba
    // ------------------------------------------------------------------

    private void escribirDirectamente(EstadoPartida estado) throws IOException {
        try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(archivo))) {
            salida.writeObject(estado);
        }
    }

    private void assertSePuedeGuardarYCargarUnaPartidaValida(GestorPersistencia gestorUsado)
            throws PersistenciaException {
        JuegoMemoria juego = new JuegoMemoria();
        juego.iniciarPartida(Nivel.FACIL);
        gestorUsado.guardar(juego.exportarEstado());

        EstadoPartida cargado = new GestorPersistencia(archivo).cargar();
        assertEquals(Nivel.FACIL, cargado.getNivel());
        assertEquals(0, cargado.getIntentos());
        assertEquals(0, cargado.getParejasEncontradas());
    }

    private static String describir(EstadoPartida estado) {
        return "nivel=" + estado.getNivel()
                + ", intentos=" + estado.getIntentos()
                + ", parejas=" + estado.getParejasEncontradas();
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
}
