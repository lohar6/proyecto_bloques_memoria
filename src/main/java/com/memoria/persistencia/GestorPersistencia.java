package com.memoria.persistencia;

import com.memoria.modelo.EstadoBloque;
import com.memoria.modelo.EstadoPartida;
import com.memoria.modelo.Nivel;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Guarda y carga la partida en un unico archivo binario local usando
 * serializacion nativa de Java.
 */
public class GestorPersistencia {

    /** Nombre del archivo de partida guardada en el directorio de trabajo. */
    public static final String NOMBRE_ARCHIVO = "partida_guardada.bin";

    private final Path rutaArchivo;

    /** Crea un gestor que trabaja sobre {@code partida_guardada.bin}. */
    public GestorPersistencia() {
        this(Paths.get(NOMBRE_ARCHIVO));
    }

    /**
     * Crea un gestor que trabaja sobre la ruta indicada.
     * Util para pruebas o para ubicar el archivo en otra carpeta.
     */
    public GestorPersistencia(Path rutaArchivo) {
        if (rutaArchivo == null) {
            throw new IllegalArgumentException("La ruta del archivo no puede ser nula");
        }
        this.rutaArchivo = rutaArchivo;
    }

    public Path getRutaArchivo() {
        return rutaArchivo;
    }

    /**
     * Guarda el estado en el archivo binario, reemplazando el anterior.
     * La escritura se hace primero en un archivo temporal para no dejar
     * el archivo anterior a medias si ocurre un error.
     *
     * @param estado estado de partida a guardar
     * @throws PersistenciaException si el estado no es valido o falla la escritura
     */
    public void guardar(EstadoPartida estado) throws PersistenciaException {
        validarEstado(estado);

        Path destino = rutaArchivo.toAbsolutePath();
        Path directorio = destino.getParent();
        Path temporal = null;
        try {
            if (directorio != null) {
                Files.createDirectories(directorio);
            }
            temporal = Files.createTempFile(directorio, "partida_guardada_", ".tmp");
            try (ObjectOutputStream salida = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporal)))) {
                salida.writeObject(estado);
            }
            try {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                // Algunos sistemas de archivos (p. ej. Windows con ciertas unidades)
                // rechazan el movimiento atomico sobre un archivo existente.
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo guardar la partida: " + e.getMessage(), e);
        } finally {
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException ignorado) {
                    // No se puede hacer nada mas si falla la limpieza del temporal.
                }
            }
        }
    }

    /**
     * Carga y valida la partida guardada.
     *
     * @return el estado de la partida cargado
     * @throws PersistenciaException si no existe el archivo, esta corrupto o los
     *         datos no son consistentes
     */
    public EstadoPartida cargar() throws PersistenciaException {
        if (!Files.exists(rutaArchivo)) {
            throw new PersistenciaException("No hay una partida guardada");
        }

        try (ObjectInputStream entrada = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(rutaArchivo)))) {
            Object objeto = entrada.readObject();
            if (!(objeto instanceof EstadoPartida)) {
                throw new PersistenciaException(
                        "El archivo no contiene una partida valida (tipo de objeto inesperado)");
            }
            EstadoPartida estado = (EstadoPartida) objeto;
            validarEstado(estado);
            return estado;
        } catch (PersistenciaException e) {
            throw e;
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            throw new PersistenciaException(
                    "No se pudo cargar la partida: el archivo esta corrupto o es ilegible ("
                            + e.getMessage() + ")", e);
        }
    }

    /**
     * Comprueba que el estado sea internamente consistente.
     *
     * @throws PersistenciaException si algun dato no es valido
     */
    private void validarEstado(EstadoPartida estado) throws PersistenciaException {
        if (estado == null) {
            throw new PersistenciaException("La partida es nula");
        }

        Nivel nivel = estado.getNivel();
        if (nivel == null) {
            throw new PersistenciaException("La partida no tiene un nivel valido");
        }

        String[][] simbolos = estado.getSimbolos();
        EstadoBloque[][] estados = estado.getEstados();
        if (simbolos == null || estados == null) {
            throw new PersistenciaException("La partida no contiene el tablero de bloques");
        }

        int filas = nivel.getFilas();
        int columnas = nivel.getColumnas();
        if (simbolos.length != filas || estados.length != filas) {
            throw new PersistenciaException(
                    "Las dimensiones del tablero no coinciden con el nivel " + nivel.getNombreVisible()
                            + " (se esperaban " + filas + " filas x " + columnas + " columnas)");
        }

        int bloquesEmparejados = 0;
        for (int fila = 0; fila < filas; fila++) {
            if (simbolos[fila] == null || simbolos[fila].length != columnas
                    || estados[fila] == null || estados[fila].length != columnas) {
                throw new PersistenciaException(
                        "Las dimensiones del tablero no coinciden con el nivel " + nivel.getNombreVisible()
                                + " (se esperaban " + filas + " filas x " + columnas + " columnas)");
            }
            for (int columna = 0; columna < columnas; columna++) {
                if (simbolos[fila][columna] == null || simbolos[fila][columna].isBlank()) {
                    throw new PersistenciaException(
                            "El bloque en la posicion (" + fila + ", " + columna + ") no tiene simbolo");
                }
                EstadoBloque estadoBloque = estados[fila][columna];
                if (estadoBloque == null) {
                    throw new PersistenciaException(
                            "El bloque en la posicion (" + fila + ", " + columna + ") no tiene estado");
                }
                if (estadoBloque == EstadoBloque.VOLTEADO) {
                    throw new PersistenciaException(
                            "La partida contiene bloques volteados pendientes de resolver");
                }
                if (estadoBloque == EstadoBloque.EMPAREJADO) {
                    bloquesEmparejados++;
                }
            }
        }

        if (estado.getIntentos() < 0) {
            throw new PersistenciaException("El numero de intentos no puede ser negativo");
        }

        if (bloquesEmparejados % 2 != 0
                || estado.getParejasEncontradas() != bloquesEmparejados / 2) {
            throw new PersistenciaException(
                    "El numero de parejas encontradas no coincide con los bloques emparejados del tablero");
        }
    }
}
