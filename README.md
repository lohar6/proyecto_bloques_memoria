# Bloques de memoria

Juego de escritorio de encontrar parejas de símbolos en un tablero, desarrollado en Java 17 con JavaFX, FXML y CSS separado. El proyecto sigue una separación tipo MVC: el modelo contiene la lógica pura del juego sin depender de JavaFX, la persistencia guarda y recupera partidas en un archivo binario y el controlador conecta el modelo con la interfaz gráfica.

## Cómo se juega

1. Elige un nivel en el desplegable (`Fácil`, `Intermedio` o `Avanzado`) y pulsa **Nueva partida**.
2. Pulsa un bloque oculto (`?`) para voltearlo y luego otro bloque para buscar su pareja.
3. Si los símbolos coinciden, ambos bloques quedan emparejados en verde con una marca `✓` y puedes continuar de inmediato con el siguiente turno.
4. Si no coinciden, ambos quedan visibles durante 1 segundo (durante ese tiempo se ignoran los clics) y después vuelven a ocultarse. Cada segundo bloque elegido suma un intento.
5. Cuando todas las parejas están encontradas se muestra el número total de intentos realizados.

### Niveles

| Nivel | Nombre visible | Tablero | Bloques | Parejas |
|-------|----------------|---------|---------|---------|
| `FACIL` | Fácil | 2 × 4 | 8 | 4 |
| `INTERMEDIO` | Intermedio | 4 × 4 | 16 | 8 |
| `AVANZADO` | Avanzado | 4 × 6 | 24 | 12 |

Cada pareja usa un símbolo Unicode distinto (`★`, `♦`, `♣`, `♠`, `▲`, `●`, `■`, `♥`, `☀`, `✿`, `♫`, `⚡`), que aparece exactamente dos veces en el tablero. La posición de los símbolos se mezcla aleatoriamente al iniciar cada partida.

### Guardar y continuar partida

- **Guardar partida** solo se habilita cuando la partida puede guardarse: hay una partida en curso, no ha terminado, no hay ningún bloque volteado esperando al segundo y no hay una pareja fallida pendiente de ocultar.
- La partida se guarda con serialización binaria nativa de Java (`Serializable`, `ObjectOutputStream` y `ObjectInputStream`) en un único archivo local: `partida_guardada.bin`, en el directorio de trabajo. Cada guardado exitoso reemplaza el archivo anterior.
- **Continuar partida** carga el archivo (si no existe muestra `No hay una partida guardada`), valida que los datos sean consistentes y restaura el tablero con la misma distribución, las parejas ya encontradas en estado emparejado, el resto ocultas, el nivel, los intentos y las parejas encontradas.
- Si el archivo está corrupto o contiene datos inválidos se informa del error sin cerrar la aplicación y se puede iniciar una partida nueva.

## Organización del proyecto

```text
Bloques de memoria/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/memoria/
    │   │       ├── app/
    │   │       │   └── MainApp.java              # Punto de entrada JavaFX: carga el FXML y abre la ventana
    │   │       ├── modelo/
    │   │       │   ├── Nivel.java                # Enum de niveles y dimensiones del tablero
    │   │       │   ├── EstadoBloque.java         # Enum: OCULTO, VOLTEADO, EMPAREJADO
    │   │       │   ├── Bloque.java               # Celda del tablero (fila, columna, símbolo, estado)
    │   │       │   ├── JuegoMemoria.java         # Lógica pura del juego (sin JavaFX)
    │   │       │   └── EstadoPartida.java        # Instantánea serializable de una partida
    │   │       ├── persistencia/
    │   │       │   ├── GestorPersistencia.java   # Guardar/cargar y validar partida_guardada.bin
    │   │       │   └── PersistenciaException.java# Excepción verificada de persistencia
    │   │       └── controlador/
    │   │           └── MemoriaController.java    # Eventos, pausa de 1 s, mensajes y refresco de la vista
    │   └── resources/
    │       └── com/memoria/vista/
    │           ├── memoria-view.fxml             # Vista JavaFX compatible con Scene Builder
    │           └── estilos.css                   # Estilos visuales separados
    └── test/
        └── java/
            └── com/memoria/
                ├── modelo/
                │   ├── NivelTest.java
                │   └── JuegoMemoriaTest.java
                └── persistencia/
                    ├── GestorPersistenciaTest.java
                    └── RecuperacionPartidaTest.java
```

### Responsabilidades de cada paquete

- **`com.memoria.app`**: arranque de la aplicación JavaFX (`MainApp`).
- **`com.memoria.modelo`**: reglas del juego, niveles, bloques y estado serializable de la partida. Ninguna clase de este paquete importa `javafx.*`.
- **`com.memoria.persistencia`**: lectura, escritura y validación del archivo binario de partida guardada.
- **`com.memoria.controlador`**: controlador FXML que atiende los eventos de la interfaz, controla la pausa de 1 segundo de las parejas fallidas y actualiza tablero, resumen, mensajes y botones.
- **`src/main/resources/com/memoria/vista`**: vista FXML y hoja de estilos CSS.
- **`src/test/java`**: pruebas unitarias con JUnit 5.

## Requisitos

- **Java 17** (JDK 17; el `pom.xml` fija `maven.compiler.source` y `maven.compiler.target` en `17`). También funciona con un JDK superior compilando para Java 17.
- **Apache Maven 3.9 o superior** disponible en el `PATH` (`mvn`).
- No hace falta instalar JavaFX por separado: Maven descarga las dependencias `javafx-controls` y `javafx-fxml` (versión 21.0.5) y el `javafx-maven-plugin` (0.0.8).
- Las pruebas usan JUnit 5 (`junit-jupiter` 5.11.4), también gestionado por Maven.

Verificar la instalación:

```bash
java -version
mvn -version
```

> **Nota:** si `mvn` no se reconoce en tu terminal, instala Apache Maven y añádelo al `PATH`, o abre el proyecto en IntelliJ IDEA y usa su Maven integrado (o ejecuta `mvn.cmd` desde la carpeta `plugins/maven-plugin/lib/maven3/bin` de la instalación de IntelliJ IDEA).

## Compilación, ejecución y pruebas paso a paso

Abre una terminal y sitúate en la raíz del proyecto (la carpeta que contiene `pom.xml`):

```bash
cd "ruta/a/Bloques de memoria"
```

### 1. Compilar el proyecto

```bash
mvn compile
```

Si aparece `BUILD SUCCESS`, las clases se han compilado en `target/classes`. Para una compilación limpia desde cero:

```bash
mvn clean compile
```

### 2. Ejecutar la aplicación

```bash
mvn javafx:run
```

Se abrirá la ventana **Bloques de memoria** con la vista FXML y la hoja de estilos `estilos.css`. Para cerrar la aplicación, pulsa el botón de cerrar de la ventana o `Ctrl + C` en la terminal.

### 3. Ejecutar las pruebas

```bash
mvn test
```

Maven compila las clases principales y las de prueba, ejecuta toda la suite con JUnit 5 y muestra el resumen. Los informes detallados quedan en `target/surefire-reports/`. Para ejecutar la suite desde cero:

```bash
mvn clean test
```

## Resumen de las pruebas realizadas

La suite contiene **35 pruebas unitarias** repartidas en cuatro clases:

| Clase de prueba | Pruebas | Qué verifica |
|-----------------|---------|--------------|
| `NivelTest` | 10 | Propiedades de los tres niveles (nombre, dimensiones, bloques y parejas); creación correcta de los tableros 2×4, 4×4 y 4×6; que cada símbolo aparece exactamente 2 veces; que cada tablero se puede completar; y que el nivel avanzado usa 12 símbolos distintos. |
| `JuegoMemoriaTest` | 10 | Reglas de turno: dos bloques iguales quedan `EMPAREJADO` y se puede seguir de inmediato; dos distintos quedan `VOLTEADO` y vuelven a `OCULTO` al llamar a `ocultarParejaNoCoincidente()`; clic repetido en el mismo bloque o en uno ya emparejado no suma intento; clic durante el bloqueo de pausa se ignora sin sumar intentos; la partida detecta su finalización y bloquea acciones posteriores; entradas inválidas y partida sin iniciar. |
| `GestorPersistenciaTest` | 10 | Archivo por defecto `partida_guardada.bin`; cargar sin archivo lanza `PersistenciaException` con el mensaje exacto `"No hay una partida guardada"`; archivos corruptos, vacíos, con texto plano, con un objeto de tipo inválido o con un estado inconsistente lanzan `PersistenciaException` sin inutilizar el gestor; guardados inválidos no escriben archivo; cada guardado reemplaza al anterior sin dejar temporales. |
| `RecuperacionPartidaTest` | 5 | Recuperación completa en los tres niveles: se comete un fallo, se encuentra una pareja, se guarda entre intentos, se carga desde cero con un `GestorPersistencia` y un `JuegoMemoria` nuevos, se comprueba que se conservan nivel, posición exacta de cada símbolo, estados (`EMPAREJADO`/`OCULTO`), parejas e intentos, y se completa la partida recuperada; restaurar un estado inconsistente no altera la partida en curso. |

### Resultados de la última ejecución de `mvn test`

```text
[INFO] Running com.memoria.modelo.JuegoMemoriaTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.memoria.modelo.NivelTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.memoria.persistencia.GestorPersistenciaTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.memoria.persistencia.RecuperacionPartidaTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] Results:
[INFO]
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] BUILD SUCCESS
```

**Conclusión:** las 35 pruebas pasan correctamente (0 fallos, 0 errores, 0 omitidas). La compilación también finaliza con `BUILD SUCCESS`; el único aviso de `javac` es la recomendación de usar `--release 17` en lugar de `-source 17 -target 17`, que se mantiene tal como se pidió en el `pom.xml`.
