package es.sanalberto.daniel.pacman.config;

import java.util.List;

/**
 * [Módulo: Configuración / Constantes]
 * Constantes globales de reglas, física, tiempos y catálogo de niveles (sin dependencias de JavaFX).
 */
public final class GameConfig {

    private GameConfig() {
    }

    public static final int CELL = 26;               // px por celda
    public static final int HUD_H = 56;              // alto del HUD
    public static final int START_LIVES = 3;

    public static final int DOT_SCORE = 10;
    public static final int POWER_SCORE = 50;
    public static final int GHOST_SCORE = 250;
    public static final int FRUIT_SCORE = 100;

    public static final int PAC_BASE = 120;          // px/s
    public static final int FRUIT_INTERVAL = 12_000; // reaparece cada 12 s (ms)
    public static final int FRUIT_LIFE = 8_000;      // vive 8 s (ms)
    public static final int GHOSTS_PER_LEVEL = 4;

    public static final double DEFAULT_FRIGHTENED_RATIO = 0.94;

    /** Duración de cada fase scatter/chase global (segundos). */
    public static final double[] MODE_SEQ = {7, 20, 7, 20, 5, 20, 5};
    /** Indica si cada fase de MODE_SEQ es persecución (true) o dispersión (false). */
    public static final boolean[] MODE_IS_CHASE = {false, true, false, true, false, true, true};

    /** Configuración ordenada de los 6 niveles del juego. */
    public static final List<LevelConfig> LEVELS = List.of(
            new LevelConfig("NIVEL 1 · Tranquilo", 62.0, 8.0, 0.76),
            new LevelConfig("NIVEL 2 · Animado", 82.0, 7.0, 0.83),
            new LevelConfig("NIVEL 3 · Rápido", 102.0, 6.0, 0.89),
            new LevelConfig("NIVEL 4 · Frenético", 122.0, 5.0, 0.94),
            new LevelConfig("NIVEL 5 · Laberinto", 142.0, 4.5, 0.96),
            new LevelConfig("NIVEL 6 · Maestro", 162.0, 4.0, 0.98)
    );

    public static LevelConfig getLevel(int levelIdx) {
        if (levelIdx < 0 || levelIdx >= LEVELS.size()) {
            return LEVELS.get(0);
        }
        return LEVELS.get(levelIdx);
    }

    public static double getFrightenedRatio(int levelIdx) {
        if (levelIdx >= 0 && levelIdx < LEVELS.size()) {
            return LEVELS.get(levelIdx).frightenedRatio();
        }
        return DEFAULT_FRIGHTENED_RATIO;
    }

    public static boolean isGlobalChase(int modeIndex) {
        return modeIndex >= MODE_SEQ.length || MODE_IS_CHASE[modeIndex];
    }
}
