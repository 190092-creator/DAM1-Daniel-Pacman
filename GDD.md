# Game Design Document (GDD) - Pac-Man Arcade
**Autor:** [Tu Nombre]

## 1. Concepto Central
> Un juego arcade de laberintos en 2D donde el jugador controla a Pac-Man para devorar todos los puntos del mapa mientras esquiva a cuatro fantasmas que lo persiguen, utilizando píldoras de poder para invertir los papeles temporalmente.

## 2. Bucle Principal y Mecánicas (Reglas del Sistema)
- **Condición de victoria:** El jugador suma `10` puntos por cada punto pequeño (`Pellet`) comido, `50` puntos por cada píldora de poder (`PowerPellet`) y `200` puntos por cada fantasma asustado devorado. El jugador gana la partida al recoger el 100% de los puntos y píldoras del laberinto.
- **Condición de derrota:** El jugador empieza con `3` vidas. Pierde `1` vida si un fantasma en estado normal (no asustado) colisiona con Pac-Man (ambos regresan a sus posiciones iniciales). Si las vidas llegan a `0`, el juego termina en derrota.
- **Controles:** 
  - `Flecha Arriba` / `W`: Cambiar dirección hacia arriba.
  - `Flecha Abajo` / `S`: Cambiar dirección hacia abajo.
  - `Flecha Izquierda` / `A`: Cambiar dirección hacia la izquierda.
  - `Flecha Derecha` / `D`: Cambiar dirección hacia la derecha.
  - `Espacio`: Iniciar partida desde la pantalla de inicio.
  - `R`: Reiniciar partida desde la pantalla de Victoria o Game Over.
  - *Nota técnica:* El cambio de dirección se almacena en un búfer (`siguienteDireccion`) y se ejecuta automáticamente en cuanto la casilla adyacente en esa dirección esté libre de muros.
- **Física y Movimiento:** Movimiento continuo basado en cuadrícula (matriz bidimensional de `20x20` casillas de `30x30` píxeles cada una). Las entidades no atraviesan muros (`1` en la matriz) y se detienen al chocar frontalmente con uno. Existen dos túneles laterales en la fila central (`fila 10`, columnas `0` y `19`): si una entidad sale por el borde izquierdo, reaparece instantáneamente en el borde derecho y viceversa. No hay gravedad.

## 3. Entidades (Mapeo de Clases)
- **Jugador (`PacMan`):** Guarda posición `(x, y)` en píxeles, dirección actual, siguiente dirección solicitada, velocidad, ángulo de apertura de boca (para animación) y vidas restantes (`3`). Métodos: `mover()`, `cambiarDireccion()`, `reiniciarPosicion()`, `dibujar(Graphics2D g)`.
- **Enemigo (`Fantasma`):** Guarda posición `(x, y)`, color identificador (`Color`), dirección actual, velocidad, estado (`PERSIGUIENDO`, `ASUSTADO`, `COMIDO`) y temporizador del estado asustado (`7 segundos`). Métodos: `mover(int[][] mapa, PacMan jugador)`, `activarModoAsustado()`, `actualizarEstado()`, `reiniciarPosicion()`, `dibujar(Graphics2D g)`.
- **Tablero / Mapa (`Laberinto`):** Contiene la matriz `int[][]` del nivel (`0` = vacío, `1` = muro, `2` = punto normal, `3` = píldora de poder, `4` = puerta casa fantasmas) y el contador de puntos restantes. Métodos: `esMuro(int fila, int col)`, `consumirItem(int fila, int col)`, `dibujar(Graphics2D g)`.
- **Gestor del Juego (`PanelJuego`):** Controla el `javax.swing.Timer` (60 FPS), la puntuación total, el estado actual de la máquina de estados, la detección de colisiones entre `PacMan` y la lista de `Fantasma`, y el renderizado general.

## 4. Máquina de Estados (Flujo de Pantallas)
1. **Estado INICIO:** Muestra el laberinto de fondo atenuado, el título `"PAC-MAN"` en amarillo en el centro y el texto parpadeante `"Pulsa ESPACIO para empezar"`.
2. **Estado JUGANDO:** Bucle principal activo (`Timer` corriendo). Pac-Man y los fantasmas se mueven, se calculan colisiones, se actualizan los temporizadores de las píldoras de poder y se suma la puntuación en tiempo real.
3. **Estado VICTORIA / FIN DEL JUEGO (GAME OVER):** Se detiene el movimiento. Muestra un recuadro central con `"¡VICTORIA!"` (si comió todos los puntos) o `"GAME OVER"` (si `vidas == 0`), la puntuación final obtenida y el mensaje `"Pulsa R para reiniciar"`.

## 5. Diseño Gráfico y de Interfaz (UI - User Interface)
- **Fondo:** Negro puro (`Color.BLACK`) para estética arcade clásica.
- **Estilo de las entidades:**
  - **Muros del Laberinto:** Rectángulos de `30x30` px rellenos de azul oscuro (`new Color(20, 20, 180)`) con borde azul brillante (`Color.BLUE`).
  - **Puntos (`Pellets`):** Círculos blancos (`Color.WHITE`) de `6x6` px centrados en su casilla.
  - **Píldoras de Poder (`PowerPellets`):** Círculos blancos (`Color.WHITE`) de `16x16` px centrados en su casilla.
  - **Pac-Man:** Arco amarillo (`Color.YELLOW`) de `26x26` px (`fillArc`) que abre y cierra la boca alternando el ángulo entre `30°` y `5°` según su dirección de movimiento.
  - **Fantasmas:** Cuerpo compuesto por un semicírculo superior y un rectángulo inferior de `26x26` px con dos círculos blancos y pupilas azules como ojos. Colores en estado normal: Rojo (`Color.RED`), Rosa (`Color.PINK`), Cian (`Color.CYAN`) y Naranja (`Color.ORANGE`). En estado `ASUSTADO`, cambian a azul eléctrico (`new Color(33, 33, 255)`).
- **Interfaz de pantalla (HUD):** Barra superior de `40` px de altura sobre el laberinto con fondo negro. A la izquierda se dibuja `"PUNTOS: [valor]"` en fuente monoespaciada blanca (`18pt`, negrita); a la derecha se dibujan círculos amarillos pequeños representando las vidas restantes.

## 6. Arquitectura y Estructura de Archivos
- **Carpeta destino:** Todo el código debe generarse dentro de `src/minijuego/`
- **Separación de responsabilidades:** 
  - `Main.java`: Crea el `JFrame`, configura el cierre, título y añade el panel principal.
  - `Constantes.java`: Almacena valores fijos (`ANCHO_VENTANA = 600`, `ALTO_VENTANA = 640`, `TAMANO_CELDA = 30`, `FPS = 60`, `VELOCIDAD_PACMAN = 3`, `VELOCIDAD_FANTASMA = 2`, puntos por ítem).
  - `EstadoJuego.java`: Enumerado (`INICIO`, `JUGANDO`, `VICTORIA`, `GAME_OVER`).
  - `PanelJuego.java`: Extiende `JPanel`, implementa `ActionListener` y `KeyListener`. Gestiona el bucle y `paintComponent`.
  - `Laberinto.java`, `PacMan.java`, `Fantasma.java`: Clases de modelo independientes sin dependencias de ventana.

## 7. Mejoras Futuras (El "Backlog" de la Visión)
- **Idea 1:** Implementar inteligencia artificial diferenciada por personalidad para cada fantasma (persecución directa, emboscada adelantada, patrulla aleatoria) usando búsqueda de caminos (A* o BFS).
- **Idea 2:** Añadir efectos de sonido sintetizados mediante `javax.sound.sampled` (waka-waka al comer, sirena de fondo y sonido de muerte).
- **Idea 3:** Incorporar frutas de bonificación (cerezas, fresas) que aparezcan temporalmente en el centro del mapa y un sistema de múltiples niveles con dificultad progresiva.

---

## La Instrucción Inicial (Prompt para la Inteligencia Artificial)

> "Eres un agente de desarrollo integrado en este entorno de trabajo. Tu objetivo es implementar el minijuego descrito en este Documento de Diseño (`GDD.md`).
> **Tus reglas operativas son:**
> 1. **Análisis previo:** Antes de escribir una sola línea de código, lee todo el GDD. Si detectas alguna ambigüedad lógica, una regla que se contradiga, o la falta de un dato crucial para el juego (como la matriz exacta del mapa `20x20` o la lógica de movimiento de los fantasmas), detente y hazme una pregunta directa para aclararlo.
> 2. **Restricción de Alcance:** Cíñete estrictamente a las mecánicas descritas. Ignora la sección 'Mejoras Futuras' por completo. No inventes características que no estén documentadas.
> 3. **Tecnología:** Utiliza la biblioteca gráfica estándar Java Swing. No utilices bibliotecas externas (como Maven o dependencias de terceros) ni cargues imágenes de disco; dibuja todo usando figuras geométricas (`Graphics2D`).
> 4. **Arquitectura:** Sigue la separación de archivos indicada en la sección 6. Crea clases con un único nivel de responsabilidad (por ejemplo, no mezcles la lógica de la ventana (`JFrame`) con la lógica del juego interno (`JPanel`)).
> 5. **Comportamiento:** No me devuelvas el código de golpe en un solo bloque gigantesco. Genera primero el esqueleto de las clases vacías con sus atributos y firmas de métodos dentro de `src/minijuego/` y espera mi aprobación antes de rellenar la lógica del bucle principal."