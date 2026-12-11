package es.sanalberto.daniel.pacman;

import es.sanalberto.daniel.pacman.ai.GhostAI;
import es.sanalberto.daniel.pacman.ai.GhostMover;
import es.sanalberto.daniel.pacman.ai.PacManMover;
import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GameConfig;
import es.sanalberto.daniel.pacman.config.GameState;
import es.sanalberto.daniel.pacman.config.GridPoint;
import es.sanalberto.daniel.pacman.map.GhostSpawnPathfinder;
import es.sanalberto.daniel.pacman.map.MazeBoard;
import es.sanalberto.daniel.pacman.map.MazeCatalog;
import es.sanalberto.daniel.pacman.model.FruitBonus;
import es.sanalberto.daniel.pacman.model.Ghost;
import es.sanalberto.daniel.pacman.model.GhostBehaviorState;
import es.sanalberto.daniel.pacman.model.GhostType;
import es.sanalberto.daniel.pacman.model.PacManEntity;
import es.sanalberto.daniel.pacman.model.ScorePopup;
import static es.sanalberto.daniel.pacman.config.GameConfig.*;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * PAC-MAN — JavaFX + JDK 21
 * Totalmente adaptado para JavaFX con selector de niveles, balance dinámico de velocidad,
 * hitbox estricto en paredes y pathfinding BFS directo para el regreso de los fantasmas al respawn.
 *
 * Puntuación: punto normal +10 | bola de poder +50 | fantasma +250 | fruta extra +100
 */
public final class PacMan extends Application {

    // ============================== CONSTANTES ==============================
    private static final Color BG = Color.rgb(8, 8, 22);
    private static final Color WALL_BLUE = Color.rgb(45, 65, 215);
    private static final Color WALL_INNER_BLUE = Color.rgb(120, 150, 255);
    private static final Color GATE_PINK = Color.rgb(255, 150, 220);
    private static final Color PAC_YELLOW = Color.rgb(255, 222, 50);
    private static final Color FRIGHT_BLUE = Color.rgb(38, 60, 200);
    private static final Color FRIGHT_FLASH = Color.rgb(235, 235, 255);
    private static final Color DOT_COLOR = Color.rgb(255, 185, 105);
    private static final Color[] GHOST_COLORS = {
            Color.rgb(255, 60, 60),   // Blinky (rojo)
            Color.rgb(255, 170, 190), // Pinky (rosa)
            Color.rgb(70, 220, 235),  // Inky (cian)
            Color.rgb(255, 140, 40)   // Clyde (naranja)
    };

    // ============================== ESTADO =================================
    private GameState state = GameState.MENU;
    private AnimationTimer timer;
    private Canvas canvas;
    private GraphicsContext gc;

    private MazeBoard board;
    private GhostSpawnPathfinder ghostPathfinder;
    private int levelIdx, score, lives;
    private boolean powerActive, bonusChainActive;
    private boolean isTestingSingleLevel = false;
    private double powerTime, modeClock, introClock, flashClock;
    private int modeIndex, ghostsEatenChain;

    private final PacManEntity pacMan = new PacManEntity();
    private final Ghost[] ghosts = {
            new Ghost(GhostType.BLINKY),
            new Ghost(GhostType.PINKY),
            new Ghost(GhostType.INKY),
            new Ghost(GhostType.CLYDE)
    };
    private final FruitBonus fruitBonus = new FruitBonus();
    private final List<ScorePopup> popupFx = new ArrayList<>();
    private final PacManMover pacManMover = new PacManMover();
    private final GhostAI ghostAI = new GhostAI();
    private final GhostMover ghostMover = new GhostMover(ghostAI);
    private Button btnStart, btnPause, btnMenu, btnTestLevel;
    private ComboBox<String> comboLevelTest;

    // Sprites detallados generados
    private Image imgPacClosed, imgPacHalf, imgPacOpen;
    private final Image[] imgGhosts = new Image[4];
    private Image imgGhostFrightened, imgGhostFrightenedWhite;

    /**
     * [Módulo: Recursos / Sprites]
     * Carga en memoria todas las imágenes personalizadas de Pac-Man y los fantasmas desde /sprites.
     */
    private void loadCustomSprites() {
        try {
            imgPacClosed = loadSprite("/sprites/pacman_closed.png");
            imgPacHalf   = loadSprite("/sprites/pacman_half.png");
            imgPacOpen   = loadSprite("/sprites/pacman_open.png");

            imgGhosts[0] = loadSprite("/sprites/ghost_blinky.png");
            imgGhosts[1] = loadSprite("/sprites/ghost_pinky.png");
            imgGhosts[2] = loadSprite("/sprites/ghost_inky.png");
            imgGhosts[3] = loadSprite("/sprites/ghost_clyde.png");

            imgGhostFrightened      = loadSprite("/sprites/ghost_frightened.png");
            imgGhostFrightenedWhite = loadSprite("/sprites/ghost_frightened_white.png");
        } catch (Exception e) {
            System.err.println("No se pudieron cargar los sprites personalizados: " + e.getMessage());
        }
    }

    /**
     * [Módulo: Recursos / Sprites]
     * Carga una imagen individual desde los recursos del proyecto.
     * @param resourcePath ruta del recurso dentro del classpath
     * @return la imagen cargada, o null si no se encuentra
     */
    private Image loadSprite(String resourcePath) {
        var is = getClass().getResourceAsStream(resourcePath);
        return (is != null) ? new Image(is) : null;
    }

    // ============================== ENTRY POINT ============================
    /**
     * [Módulo: Entrada / Aplicación]
     * Punto de entrada principal del programa JavaFX.
     * @param args argumentos de línea de comandos
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * [Módulo: UI / Ventana y Bucle]
     * Inicializa la ventana, el lienzo (Canvas), los botones/controles de la barra inferior,
     * los listeners de teclado/ratón y arranca el AnimationTimer principal.
     */
    @Override
    public void start(Stage stage) {
        loadCustomSprites();
        int canvasW = MazeCatalog.baseCols() * CELL;
        int canvasH = HUD_H + MazeCatalog.baseRows() * CELL;

        canvas = new Canvas(canvasW, canvasH);
        gc = canvas.getGraphicsContext2D();

        // Botones y controles
        btnStart = makeButton("▶  INICIAR", this::startGame, 115);
        btnPause = makeButton("⏸ PAUSA", this::togglePause, 105);
        btnMenu  = makeButton("MENÚ", () -> {
            state = GameState.MENU;
            syncButtons();
        }, 90);

        comboLevelTest = new ComboBox<>();
        comboLevelTest.getItems().addAll("Nivel 1", "Nivel 2", "Nivel 3", "Nivel 4", "Nivel 5", "Nivel 6");
        comboLevelTest.setValue("Nivel 1");
        comboLevelTest.setFocusTraversable(false);
        comboLevelTest.setPrefSize(105, 34);
        comboLevelTest.setStyle(
                "-fx-background-color: #22223a; " +
                "-fx-mark-color: #ffde32; " +
                "-fx-font-family: 'Monospaced', monospace; " +
                "-fx-font-weight: bold; " +
                "-fx-font-size: 13px; " +
                "-fx-background-radius: 16px; " +
                "-fx-cursor: hand;"
        );
        comboLevelTest.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item);
                setTextFill(Color.web("#ffde32"));
                setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
                setStyle("-fx-background-color: transparent;");
            }
        });

        btnTestLevel = makeButton("🧪 PROBAR", () -> {
            int selected = comboLevelTest.getSelectionModel().getSelectedIndex();
            if (selected < 0) selected = 0;
            startLevelTest(selected);
        }, 115);

        btnPause.setDisable(true);
        btnMenu.setDisable(true);

        HBox bar = new HBox(10, btnStart, comboLevelTest, btnTestLevel, btnPause, btnMenu);
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(10, 0, 10, 0));
        bar.setStyle("-fx-background-color: #0e0e22;");

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #080816;");
        root.setCenter(canvas);
        root.setBottom(bar);

        Scene scene = new Scene(root);
        scene.setOnKeyPressed(e -> handleKey(e.getCode()));

        // Clics interactivos en el menú para testear niveles
        canvas.setOnMouseClicked(e -> {
            if (state == GameState.MENU) {
                double x = e.getX();
                double y = e.getY() - HUD_H;
                double w = canvas.getWidth();
                double badgeY = 495;
                double badgeH = 50;
                if (y >= badgeY && y <= badgeY + badgeH) {
                    double badgeW = 96;
                    double gap = 12;
                    double totalW = 6 * badgeW + 5 * gap;
                    double startX = (w - totalW) / 2.0;
                    for (int lvl = 0; lvl < 6; lvl++) {
                        double bx = startX + lvl * (badgeW + gap);
                        if (x >= bx && x <= bx + badgeW) {
                            startLevelTest(lvl);
                            break;
                        }
                    }
                }
            }
        });

        stage.setTitle("PAC-MAN · JavaFX");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> timer.stop());
        stage.show();

        canvas.requestFocus();

        timer = new AnimationTimer() {
            private long lastNano = 0;

            @Override
            public void handle(long now) {
                if (lastNano == 0) {
                    lastNano = now;
                    return;
                }
                double dt = Math.min(0.05, (now - lastNano) / 1_000_000_000.0);
                lastNano = now;

                tick(dt);
                render();
            }
        };
        timer.start();
    }

    /**
     * [Módulo: UI / Componentes]
     * Crea un botón estilizado con efectos visuales (normal, hover, pulsado y deshabilitado) y acción asociada.
     * @param text texto del botón
     * @param action acción a ejecutar al pulsarlo
     * @param prefWidth ancho preferido en píxeles
     */
    private Button makeButton(String text, Runnable action, double prefWidth) {
        Button b = new Button(text);
        b.setFocusTraversable(false);
        b.setPrefSize(prefWidth, 34);

        String baseStyle = "-fx-text-fill: black; " +
                "-fx-font-family: 'Monospaced', monospace; " +
                "-fx-font-weight: bold; " +
                "-fx-font-size: 13px; " +
                "-fx-background-radius: 16px; ";

        String normalStyle = baseStyle + "-fx-background-color: #ffde32; -fx-cursor: hand;";
        String hoverStyle = baseStyle + "-fx-background-color: #ffe866; -fx-cursor: hand;";
        String pressedStyle = baseStyle + "-fx-background-color: #e6b800; -fx-cursor: hand;";
        String disabledStyle = baseStyle + "-fx-background-color: #444455; -fx-text-fill: #777788;";

        b.setStyle(normalStyle);
        b.setOnMouseEntered(e -> { if (!b.isDisabled()) b.setStyle(hoverStyle); });
        b.setOnMouseExited(e -> { if (!b.isDisabled()) b.setStyle(normalStyle); });
        b.setOnMousePressed(e -> { if (!b.isDisabled()) b.setStyle(pressedStyle); });
        b.setOnMouseReleased(e -> { if (!b.isDisabled()) b.setStyle(hoverStyle); });
        b.disabledProperty().addListener((obs, oldVal, newVal) -> b.setStyle(newVal ? disabledStyle : normalStyle));
        b.setOnAction(e -> action.run());
        return b;
    }

    // ============================== TECLADO ================================
    /**
     * [Módulo: Entrada / Controles]
     * Procesa las pulsaciones de teclado para mover a Pac-Man, pausar, iniciar partida o lanzar niveles de prueba.
     * @param code código de la tecla pulsada
     */
    private void handleKey(KeyCode code) {
        if (state == GameState.MENU) {
            switch (code) {
                case DIGIT1, NUMPAD1 -> { startLevelTest(0); return; }
                case DIGIT2, NUMPAD2 -> { startLevelTest(1); return; }
                case DIGIT3, NUMPAD3 -> { startLevelTest(2); return; }
                case DIGIT4, NUMPAD4 -> { startLevelTest(3); return; }
                case DIGIT5, NUMPAD5 -> { startLevelTest(4); return; }
                case DIGIT6, NUMPAD6 -> { startLevelTest(5); return; }
                default -> {}
            }
        }

        Direction d = switch (code) {
            case UP, W    -> Direction.UP;
            case DOWN, S  -> Direction.DOWN;
            case LEFT, A  -> Direction.LEFT;
            case RIGHT, D -> Direction.RIGHT;
            default       -> null;
        };
        if (d != null) {
            if (state == GameState.MENU) startGame();
            else if (state == GameState.PLAYING || state == GameState.PAUSED) pacMan.setQueuedDir(d);
            if (state == GameState.PAUSED) { state = GameState.PLAYING; syncButtons(); }
            return;
        }
        switch (code) {
            case P, ESCAPE -> {
                if (state == GameState.PLAYING || state == GameState.PAUSED) togglePause();
            }
            case ENTER, SPACE -> {
                if (state == GameState.MENU) startGame();
                else if (state == GameState.GAME_OVER || state == GameState.WIN) {
                    state = GameState.MENU;
                    syncButtons();
                }
            }
            default -> {}
        }
    }

    /**
     * [Módulo: Estado de Juego / UI]
     * Alterna el estado entre jugando (PLAYING) y pausado (PAUSED) y actualiza la barra de botones.
     */
    private void togglePause() {
        if (state == GameState.PLAYING) state = GameState.PAUSED;
        else if (state == GameState.PAUSED) state = GameState.PLAYING;
        syncButtons();
    }

    /**
     * [Módulo: UI / Controles]
     * Sincroniza textos y disponibilidad (habilitado/deshabilitado) de los botones y el selector según el estado actual.
     */
    private void syncButtons() {
        boolean inGame = (state == GameState.PLAYING || state == GameState.PAUSED);
        btnStart.setText(inGame ? "↻ REINICIAR" : "▶  INICIAR");
        btnPause.setDisable(!inGame);
        btnPause.setText(state == GameState.PAUSED ? "▶ SEGUIR" : "⏸ PAUSA");
        btnMenu.setDisable(state == GameState.MENU);
        comboLevelTest.setDisable(state != GameState.MENU);
        btnTestLevel.setDisable(state != GameState.MENU);
    }

    // ============================== NIVELES ================================
    /**
     * [Módulo: Niveles / Gestión de Partida]
     * Inicia una nueva partida completa desde el nivel 1 con puntuación a 0 y vidas iniciales.
     */
    private void startGame() {
        score = 0;
        lives = START_LIVES;
        levelIdx = 0;
        isTestingSingleLevel = false;
        pacMan.setSpawnGrace(0);
        loadLevel(0);
        state = GameState.LEVEL_INTRO;
        introClock = 2.0;
        syncButtons();
        canvas.requestFocus();
    }

    /**
     * [Módulo: Niveles / Gestión de Partida]
     * Inicia una partida de prueba aislada en un nivel concreto.
     * @param idx índice del nivel a probar (0 a MAZES.length - 1)
     */
    private void startLevelTest(int idx) {
        if (idx < 0 || idx >= MazeCatalog.count()) idx = 0;
        score = 0;
        lives = START_LIVES;
        levelIdx = idx;
        isTestingSingleLevel = true;
        pacMan.setSpawnGrace(0);
        loadLevel(idx);
        state = GameState.LEVEL_INTRO;
        introClock = 2.0;
        syncButtons();
        canvas.requestFocus();
    }

    /**
     * [Módulo: Mapas / Niveles]
     * Construye la matriz del laberinto del nivel indicado, ubica spawns, rellena pasillos con puntos,
     * calcula distancias BFS para los fantasmas, posiciona la fruta extra y reinicia contadores.
     * @param idx índice del laberinto en MAZES
     */
    private void loadLevel(int idx) {
        board = MazeBoard.fromLevel(idx);
        ghostPathfinder = new GhostSpawnPathfinder(board);

        GridPoint[] corners = board.scatterCorners();
        for (int i = 0; i < GHOSTS_PER_LEVEL; i++) {
            ghosts[i].setScatterTarget(corners[i]);
        }

        modeClock = 0;
        modeIndex = 0;
        fruitBonus.resetForLevel(board.fruitCell());
        bonusChainActive = false;
        resetPositions();
    }

    /**
     * [Módulo: Niveles / Entidades]
     * Restablece las posiciones, direcciones y estados iniciales de Pac-Man y de todos los fantasmas en el nivel actual.
     */
    private void resetPositions() {
        pacMan.resetForLevel(board.pacSpawn());
        GridPoint ghostSpawnPoint = board.ghostSpawn();

        // Todos los fantasmas salen exactamente en el centro / punto de respawn al empezar nivel
        for (Ghost g : ghosts) {
            g.resetToSpawn(ghostSpawnPoint);
        }
        powerActive = false;
        powerTime = 0;
    }

    // ============================== BUCLE ==================================
    /**
     * [Módulo: Bucle de Juego]
     * Avanza los temporizadores globales (animación de boca, inmunidad, intros, popups) y delega la actualización lógica en PLAYING.
     * @param dt tiempo transcurrido desde el fotograma anterior (en segundos)
     */
    private void tick(double dt) {
        pacMan.advanceTimers(dt); // Animación de la boca comiendo y protección de spawn

        if (state == GameState.PLAYING) {
            update(dt);
        } else if (state == GameState.LEVEL_INTRO) {
            introClock -= dt;
            if (introClock <= 0) state = GameState.PLAYING;
        }
        if (state == GameState.GAME_OVER) {
            pacMan.tickDeathAnimation();
        }
        popupFx.removeIf(p -> p.advanceAndIsExpired(dt));
        if (flashClock > 0) flashClock -= dt;
    }

    /**
     * [Módulo: Bucle de Juego]
     * Actualiza la lógica activa de la partida: modo poder, ciclos scatter/chase, aparición de fruta, movimiento y colisiones.
     * @param dt tiempo transcurrido desde el fotograma anterior (en segundos)
     */
    private void update(double dt) {
        // Modo poder
        if (powerActive) {
            powerTime -= dt;
            if (powerTime <= 0) {
                powerActive = false;
                for (Ghost g : ghosts) {
                    g.setFrightened(false);
                    g.setImmuneToPower(false);
                }
            }
        }
        // Secuencia scatter/chase
        if (modeIndex < MODE_SEQ.length) {
            modeClock += dt;
            if (modeClock >= MODE_SEQ[modeIndex]) {
                modeClock = 0;
                modeIndex++;
                ghostMover.reverseAllRoaming(ghosts);
            }
        }
        // Fruta
        fruitBonus.update(dt);

        pacManMover.move(pacMan, board, levelIdx, dt);
        boolean chase = GameConfig.isGlobalChase(modeIndex);
        for (Ghost g : ghosts) {
            ghostMover.move(g, board, ghostPathfinder, pacMan, ghosts[0], levelIdx, powerActive, chase, dt);
        }
        checkCollisions();

        if (board.dotsLeft() <= 0) nextLevel();
    }

    // ============================ COLISIONES ===============================
    /**
     * [Módulo: Colisiones / Reglas]
     * Detecta y resuelve colisiones de Pac-Man con puntos, bolas de poder, fruta extra y fantasmas.
     */
    private void checkCollisions() {
        double pacX = pacMan.x(), pacY = pacMan.y();
        int pr = (int) Math.floor(pacY / CELL), pc = (int) Math.floor(pacX / CELL);
        char consumed = board.consumeItemAt(pr, pc);
        if (consumed == '.') {
            addScore(DOT_SCORE, pc, pr);
        } else if (consumed == 'o') {
            addScore(POWER_SCORE, pc, pr);
            powerActive = true;
            powerTime = GameConfig.getLevel(levelIdx).powerDurationSeconds();
            ghostsEatenChain = 0;
            for (Ghost g : ghosts) {
                // Si Pac-Man se toma otra bola de poder, vuelven a ser comestibles
                g.setImmuneToPower(false);
                if (g.behaviorState() == GhostBehaviorState.ROAMING) {
                    g.setFrightened(true);
                    g.setDir(g.dir().opposite());
                } else if (g.behaviorState() == GhostBehaviorState.IN_HOUSE
                        || g.behaviorState() == GhostBehaviorState.EXITING_HOUSE) {
                    g.setFrightened(true);
                }
            }
        }
        // Fruta extra (+100)
        if (fruitBonus.tryCollect(pacX, pacY, pr, pc)) {
            bonusChainActive = true;
            GridPoint fruitCell = fruitBonus.cell();
            addScore(FRUIT_SCORE, fruitCell.x(), fruitCell.y());
        }
        // Fantasmas
        for (Ghost g : ghosts) {
            if (g.behaviorState() != GhostBehaviorState.ROAMING) continue;
            if (Math.hypot(g.x() - pacX, g.y() - pacY) < CELL * 0.72) {
                if (g.isVulnerable()) {
                    // Pac-Man come al fantasma (solo si está asustado y no es inmune)
                    ghostsEatenChain++;
                    int pts = GHOST_SCORE * ghostsEatenChain; // 250, 500, 1000...
                    addScore(pts, (int) (g.x() / CELL), (int) (g.y() / CELL));
                    g.setBehaviorState(GhostBehaviorState.RETURNING_EYES); // Pasa a ser ojos
                    g.setFrightened(false);                              // Ya no es comestible mientras va como ojos
                    int curC = (int) Math.round((g.x() - CELL / 2.0) / CELL);
                    int curR = (int) Math.round((g.y() - CELL / 2.0) / CELL);
                    g.setX(curC * CELL + CELL / 2.0);
                    g.setY(curR * CELL + CELL / 2.0);
                    ghostAI.chooseDirection(
                            g,
                            curR,
                            curC,
                            true,
                            board,
                            ghostPathfinder,
                            pacMan,
                            ghosts[0],
                            GameConfig.isGlobalChase(modeIndex)
                    );
                } else if (pacMan.spawnGrace() <= 0) {
                    // Fantasma normal (o que ya revivió en el respawn ignorando el modo poder): mata a Pac-Man
                    pacDie();
                    return;
                }
            }
        }
    }

    /**
     * [Módulo: Puntuación / Efectos]
     * Suma puntos al marcador, genera un popup flotante en la celda indicada y activa destello si se comió un fantasma.
     * @param pts cantidad de puntos a sumar
     * @param c columna donde mostrar el popup
     * @param r fila donde mostrar el popup
     */
    private void addScore(int pts, int c, int r) {
        score += pts;
        popupFx.add(ScorePopup.atCell(c, r, pts));
        if (pts >= GHOST_SCORE) flashClock = 0.18;
    }

    /**
     * [Módulo: Colisiones / Reglas]
     * Gestiona la pérdida de una vida de Pac-Man; pasa a GAME_OVER si no quedan vidas o lo reposiciona con gracia temporal.
     */
    private void pacDie() {
        lives--;
        if (lives <= 0) {
            pacMan.setDeathAnimTicks(60);
            state = GameState.GAME_OVER;
            syncButtons();
        } else {
            // Solo Pac-Man reaparece en su spawn; los fantasmas NO respawnean y el juego NO se para
            pacMan.respawnAfterLifeLoss(board.pacSpawn());
            state = GameState.PLAYING; // El juego sigue corriendo sin detenerse
            // Los fantasmas se quedan exactamente en su última posición intactos
        }
    }

    /**
     * [Módulo: Niveles / Gestión de Partida]
     * Avanza al siguiente nivel cuando se recogen todas las bolas, o declara la victoria (WIN) al completar la prueba o el último nivel.
     */
    private void nextLevel() {
        if (isTestingSingleLevel) {
            // En modo test de un nivel individual, al completarlo se muestra victoria de esa prueba
            state = GameState.WIN;
            syncButtons();
            return;
        }
        if (levelIdx + 1 >= MazeCatalog.count()) {
            state = GameState.WIN;
            syncButtons();
            return;
        }
        levelIdx++;
        loadLevel(levelIdx);
        state = GameState.LEVEL_INTRO;
        introClock = 2.0;
    }

    // ============================== PINTADO ================================
    /**
     * [Módulo: Renderizado / Gráficos]
     * Limpia el lienzo y dibuja la escena completa (HUD, menú, tablero, superposiciones y destellos) según el estado actual.
     */
    private void render() {
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        drawHud();

        gc.save();
        gc.translate(0, HUD_H);

        switch (state) {
            case MENU -> drawMenu();
            case LEVEL_INTRO -> {
                drawBoard(false);
                drawCenterText(GameConfig.getLevel(levelIdx).name(), "¡PREPÁRATE!", Color.YELLOW, Color.WHITE);
            }
            case PLAYING, PAUSED -> {
                drawBoard(true);
                if (state == GameState.PAUSED) {
                    drawOverlay("PAUSA", "Pulsa P o el botón para continuar");
                }
            }
            case GAME_OVER -> {
                drawBoard(false);
                drawOverlay("GAME OVER", "Puntuación final: " + score);
            }
            case WIN -> {
                drawBoard(false);
                String msg = isTestingSingleLevel ? "¡Nivel superado con éxito!" : "¡Enhorabuena!";
                drawOverlay("¡HAS GANADO!", "Puntuación final: " + score + " · " + msg);
            }
        }

        if (flashClock > 0) {
            gc.setFill(Color.rgb(255, 255, 255, 0.35));
            gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight() - HUD_H);
        }

        gc.restore();
    }

    /**
     * [Módulo: Renderizado / HUD]
     * Dibuja la barra superior con la puntuación, el nombre del nivel, las vidas restantes y el indicador de poder activo.
     */
    private void drawHud() {
        double w = canvas.getWidth();
        gc.setFill(Color.rgb(14, 14, 34));
        gc.fillRect(0, 0, w, HUD_H);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 16));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText("PUNTOS: " + score, 16, 20);

        gc.setTextAlign(TextAlignment.CENTER);
        String lvlTitle = GameConfig.getLevel(levelIdx).name();
        if (isTestingSingleLevel) lvlTitle += " [TEST]";
        gc.fillText(lvlTitle, w / 2.0, 20);

        // Vidas restantes
        for (int i = 0; i < lives; i++) {
            if (imgPacClosed != null) {
                gc.drawImage(imgPacClosed, w - 38 - i * 26, 8, 22, 22);
            } else {
                gc.setFill(PAC_YELLOW);
                gc.fillArc(w - 36 - i * 26, 10, 20, 20, 30, 300, ArcType.ROUND);
            }
        }

        if (powerActive) {
            gc.setFill(Color.rgb(120, 200, 255));
            gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText("¡PODER!", 16, 42);
        }
    }

    /**
     * [Módulo: Renderizado / Tablero]
     * Dibuja los muros, puertas, puntos, bolas de poder, fruta extra y, si se indica, las entidades y popups de puntuación.
     * @param entities true para renderizar también fantasmas, Pac-Man y popups flotantes
     */
    private void drawBoard(boolean entities) {
        double w = canvas.getWidth(), h = canvas.getHeight() - HUD_H;
        gc.setFill(BG);
        gc.fillRect(0, 0, w, h);

        // Muros y elementos del laberinto
        int rows = board.rows(), cols = board.cols();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char ch = board.cellAt(r, c);
                double x = c * CELL, y = r * CELL;
                if (ch == '#') {
                    gc.setFill(WALL_BLUE);
                    gc.fillRoundRect(x + 2, y + 2, CELL - 4, CELL - 4, 8, 8);
                    gc.setStroke(WALL_INNER_BLUE);
                    gc.setLineWidth(1.4);
                    gc.strokeRoundRect(x + 4, y + 4, CELL - 8, CELL - 8, 6, 6);
                } else if (ch == '-') {
                    gc.setFill(GATE_PINK);
                    gc.fillRect(x + 2, y + CELL / 2.0 - 2, CELL - 4, 4);
                } else if (ch == '.') {
                    gc.setFill(DOT_COLOR);
                    gc.fillOval(x + CELL / 2.0 - 3, y + CELL / 2.0 - 3, 6, 6);
                } else if (ch == 'o') {
                    gc.setFill(DOT_COLOR);
                    double pulse = 2 * Math.sin(System.currentTimeMillis() / 120.0);
                    double s = 12 + pulse;
                    gc.fillOval(x + CELL / 2.0 - s / 2.0, y + CELL / 2.0 - s / 2.0, s, s);
                }
            }
        }

        // Fruta extra (+100)
        GridPoint fruitCell = fruitBonus.cell();
        if (fruitBonus.isVisible() && fruitCell != null) {
            double fx = fruitCell.x() * CELL + CELL / 2.0, fy = fruitCell.y() * CELL + CELL / 2.0;
            int blink = ((int) (fruitBonus.remainingLifeMs() / 250)) % 2 == 0 ? 1 : 0;
            gc.setFill(blink == 1 ? Color.rgb(255, 80, 80) : Color.rgb(255, 200, 60));
            gc.fillOval(fx - 8, fy - 8, 16, 16);
            gc.setFill(Color.rgb(60, 200, 90));
            gc.fillRect(fx - 1, fy - 13, 3, 6);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 10));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText("+100", fx, fy + 20);
        }

        if (!entities) return;

        // Fantasmas
        for (Ghost g : ghosts) drawGhost(g);

        // Pac-Man: al respawnear sigue teniendo la animación de comer
        if (state == GameState.GAME_OVER && pacMan.deathAnimTicks() > 0) drawPacDeath();
        else drawPac();

        // Popups de puntos
        for (ScorePopup p : popupFx) {
            double alpha = p.alpha();
            gc.setFill(Color.color(1.0, 1.0, 1.0, alpha));
            gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText("+" + p.points(), p.x(), p.renderY());
        }
    }

    /**
     * [Módulo: Renderizado / Entidades]
     * Dibuja a Pac-Man animado según la apertura de su boca, su dirección y el parpadeo de inmunidad al reaparecer.
     */
    private void drawPac() {
        double spawnGrace = pacMan.spawnGrace();
        if (spawnGrace > 0 && ((int) (spawnGrace * 8)) % 2 == 0) {
            gc.setGlobalAlpha(0.35);
        } else {
            gc.setGlobalAlpha(1.0);
        }

        double mouthAngle = Math.abs(Math.sin(pacMan.mouthTimer() * 12.0)) * 42.0;
        Direction facing = pacMan.facingDirection();
        double pacX = pacMan.x();
        double pacY = pacMan.y();

        // Seleccionar frame del sprite según apertura de boca
        Image pacImg = (mouthAngle < 10) ? imgPacClosed
                     : (mouthAngle < 28) ? imgPacHalf
                     : imgPacOpen;

        double size = CELL - 2;

        if (pacImg != null) {
            // Rotar el sprite según la dirección
            double rotDeg = switch (facing) {
                case RIGHT -> 0.0;
                case DOWN  -> 90.0;
                case LEFT  -> 180.0;
                case UP    -> 270.0;
                default    -> 0.0;
            };
            gc.save();
            gc.translate(pacX, pacY);
            gc.rotate(rotDeg);
            gc.drawImage(pacImg, -size / 2.0, -size / 2.0, size, size);
            gc.restore();
        } else {
            // Fallback con shapes si no hay imagen
            double base = switch (facing) {
                case RIGHT -> 0.0;
                case UP    -> 90.0;
                case LEFT  -> 180.0;
                case DOWN  -> 270.0;
                default    -> 0.0;
            };
            gc.setFill(PAC_YELLOW);
            double start = base + mouthAngle;
            double extent = 360.0 - 2 * mouthAngle;
            gc.fillArc(pacX - CELL / 2.0 + 3, pacY - CELL / 2.0 + 3, CELL - 6, CELL - 6, start, extent, ArcType.ROUND);
        }

        gc.setGlobalAlpha(1.0);
    }

    /**
     * [Módulo: Renderizado / Entidades]
     * Dibuja la animación de muerte/desaparición de Pac-Man al quedarse sin vidas.
     */
    private void drawPacDeath() {
        double t = pacMan.deathAnimTicks() / 60.0; // 1.0 down to 0.0
        double openDeg = (1.0 - t) * 180.0;
        double extent = Math.max(0.0, 360.0 - 2 * openDeg);
        double start = 90.0 + openDeg;
        double pacX = pacMan.x();
        double pacY = pacMan.y();

        // Usar sprite de pacman cerrado con alpha progresivo si está disponible
        if (imgPacClosed != null) {
            double size = CELL - 2;
            gc.setGlobalAlpha(t);
            gc.save();
            gc.translate(pacX, pacY);
            gc.rotate(openDeg); // rotar mientras "muere"
            gc.drawImage(imgPacClosed, -size / 2.0, -size / 2.0, size, size);
            gc.restore();
            gc.setGlobalAlpha(1.0);
        } else {
            gc.setFill(PAC_YELLOW);
            gc.fillArc(pacX - CELL / 2.0 + 3, pacY - CELL / 2.0 + 3, CELL - 6, CELL - 6, start, extent, ArcType.ROUND);
        }
    }

    /**
     * [Módulo: Renderizado / Entidades]
     * Dibuja un fantasma (sprite o figura geométrica de respaldo) según su estado normal, asustado o solo ojos.
     * @param g fantasma a dibujar
     */
    private void drawGhost(Ghost g) {
        double x = g.x(), y = g.y();
        double size = CELL - 2;
        double drawX = x - size / 2.0;
        double drawY = y - size / 2.0;
        GhostBehaviorState mode = g.behaviorState();

        // Determinar qué sprite usar
        Image ghostImg = null;
        Color fallbackBody = null;

        if (mode == GhostBehaviorState.RETURNING_EYES) {
            // Solo ojos (volviendo al respawn): sin sprite de cuerpo, dibujar solo ojos
            fallbackBody = null;
        } else if (g.isVulnerable()) {
            // Modo asustado / parpadeo
            boolean flash = powerTime < 2.0 && (((int) (powerTime * 5)) % 2 == 0);
            ghostImg = flash ? imgGhostFrightenedWhite : imgGhostFrightened;
            if (ghostImg == null) fallbackBody = flash ? FRIGHT_FLASH : FRIGHT_BLUE;
        } else {
            // Color normal por índice
            int idx = g.index();
            if (idx < imgGhosts.length) ghostImg = imgGhosts[idx];
            if (ghostImg == null) fallbackBody = GHOST_COLORS[idx];
        }

        if (mode != GhostBehaviorState.RETURNING_EYES) {
            if (ghostImg != null) {
                gc.drawImage(ghostImg, drawX, drawY, size, size);
            } else if (fallbackBody != null) {
                // Fallback: dibujar con shapes
                gc.setFill(fallbackBody);
                gc.fillArc(x - CELL / 2.0 + 3, y - CELL / 2.0 + 3, CELL - 6, CELL - 6, 0, 180, ArcType.ROUND);
                gc.fillRect(x - CELL / 2.0 + 3, y, CELL - 6, CELL / 2.0 - 3);
                double waveW = (CELL - 6) / 3.0;
                for (int w = 0; w < 3; w++) {
                    gc.fillArc(x - CELL / 2.0 + 3 + w * waveW, y + CELL / 2.0 - 8, waveW, 8, 180, 180, ArcType.ROUND);
                }
            }
        }

        // Ojos (siempre visibles excepto en modo asustado que ya los lleva el sprite)
        boolean showEyes = mode == GhostBehaviorState.RETURNING_EYES
                || (ghostImg == null && mode != GhostBehaviorState.IN_HOUSE);
        if (showEyes) {
            gc.setFill(Color.WHITE);
            gc.fillOval(x - 8, y - 6, 7, 8);
            gc.fillOval(x + 1, y - 6, 7, 8);
            gc.setFill(Color.rgb(30, 40, 160));
            int ox = g.dir().dCol() * 2, oy = g.dir().dRow() * 2;
            gc.fillOval(x - 6 + ox, y - 4 + oy, 3, 4);
            gc.fillOval(x + 3 + ox, y - 4 + oy, 3, 4);
        }
    }

    /**
     * [Módulo: Renderizado / Pantallas]
     * Dibuja la pantalla de menú inicial con controles, puntuación, botones interactivos de test de niveles y animación decorativa.
     */
    private void drawMenu() {
        double w = canvas.getWidth(), h = canvas.getHeight() - HUD_H;
        gc.setFill(BG);
        gc.fillRect(0, 0, w, h);

        gc.setFill(PAC_YELLOW);
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 52));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText("PAC-MAN", w / 2.0, 70);

        gc.setFont(Font.font("Monospaced", FontWeight.NORMAL, 14));
        gc.setFill(Color.WHITE);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.CENTER);
        String[] lines = {
                "CONTROLES:",
                "   Mover:  W A S D   o   Flechas de dirección",
                "   Pausa:  P  o  ESC",
                "",
                "PUNTUACIÓN:",
                "   Punto normal  +10      Bola de poder  +50",
                "   Fantasma      +250     Fruta extra    +100",
                "",
                "VELOCIDAD:",
                "   Modo normal: fantasmas 1 px/s más rápidos que Pac-Man",
                "   Modo poder:  fantasmas más lentos que Pac-Man (según nivel)",
                "",
                "Pulsa ENTER, ESPACIO o el botón INICIAR para jugar todo"
        };
        double y = 130;
        for (String s : lines) {
            gc.fillText(s, w / 2.0 - 245, y);
            y += 22;
        }

        // Sección interactiva de Test de Niveles (separada limpiamente para evitar superposiciones)
        gc.setFill(Color.rgb(120, 200, 255));
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 15));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText("🧪 TESTEAR NIVEL INDEPENDIENTE (Clic o Teclas 1-6):", w / 2.0, 465);

        double badgeW = 96;
        double gap = 12;
        double totalW = 6 * badgeW + 5 * gap;
        double startX = (w - totalW) / 2.0;
        double by = 495;

        for (int lvl = 0; lvl < 6; lvl++) {
            double bx = startX + lvl * (badgeW + gap);
            gc.setFill(Color.rgb(24, 24, 52));
            gc.fillRoundRect(bx, by, badgeW, 50, 14, 14);
            gc.setStroke(Color.rgb(80, 140, 255));
            gc.setLineWidth(1.5);
            gc.strokeRoundRect(bx, by, badgeW, 50, 14, 14);

            gc.setFill(PAC_YELLOW);
            gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
            gc.fillText("NIVEL " + (lvl + 1), bx + badgeW / 2.0, by + 19);
            gc.setFill(Color.rgb(180, 210, 255));
            gc.setFont(Font.font("Monospaced", FontWeight.NORMAL, 11));
            gc.fillText("Tecla [" + (lvl + 1) + "]", bx + badgeW / 2.0, by + 36);
        }

        // Animación decorativa inferior
        double tt = System.currentTimeMillis() / 1000.0;
        double pacDecorX = (w / 2.0 - 160 + (tt * 50 % 320)) - 12;
        if (imgPacOpen != null) {
            gc.drawImage(imgPacOpen, pacDecorX, h - 93, 26, 26);
        } else {
            gc.setFill(PAC_YELLOW);
            gc.fillArc(pacDecorX, h - 90, 24, 24, 30, 300, ArcType.ROUND);
        }

        for (int i = 0; i < 4; i++) {
            double gx = w / 2.0 - 180 + i * 60;
            if (imgGhosts[i] != null) {
                gc.drawImage(imgGhosts[i], gx, h - 63, 26, 26);
            } else {
                gc.setFill(GHOST_COLORS[i]);
                gc.fillArc(gx, h - 60, 24, 24, 0, 180, ArcType.ROUND);
                gc.fillRect(gx, h - 48, 24, 12);
                gc.setFill(Color.WHITE);
                gc.fillOval(gx + 4, h - 55, 6, 7);
                gc.fillOval(gx + 14, h - 55, 6, 7);
                gc.setFill(Color.rgb(30, 40, 160));
                gc.fillOval(gx + 6, h - 53, 3, 4);
                gc.fillOval(gx + 16, h - 53, 3, 4);
            }
        }
    }

    /**
     * [Módulo: Renderizado / Pantallas]
     * Dibuja una capa semitransparente oscura sobre el tablero con un título y subtítulo centrados (pausa, derrota o victoria).
     * @param title texto principal
     * @param sub texto secundario
     */
    private void drawOverlay(String title, String sub) {
        double w = canvas.getWidth(), h = canvas.getHeight() - HUD_H;
        gc.setFill(Color.rgb(0, 0, 0, 0.67));
        gc.fillRect(0, 0, w, h);
        drawCenterText(title, sub, Color.YELLOW, Color.WHITE);
    }

    /**
     * [Módulo: Renderizado / Pantallas]
     * Dibuja dos líneas de texto centradas vertical y horizontalmente en el área de juego.
     * @param t1 texto superior (título)
     * @param t2 texto inferior (subtítulo)
     * @param c1 color del título
     * @param c2 color del subtítulo
     */
    private void drawCenterText(String t1, String t2, Color c1, Color c2) {
        double w = canvas.getWidth(), h = canvas.getHeight() - HUD_H;
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        gc.setFill(c1);
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 40));
        gc.fillText(t1, w / 2.0, h / 2.0 - 15);

        gc.setFill(c2);
        gc.setFont(Font.font("Monospaced", FontWeight.NORMAL, 16));
        gc.fillText(t2, w / 2.0, h / 2.0 + 25);
    }
}
