package es.sanalberto.daniel.pacman.model;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;

/**
 * [Módulo: Modelo / Efectos]
 * Texto flotante temporal de puntuación obtenida al comer puntos, fruta o fantasmas.
 */
public final class ScorePopup {

    private static final double MAX_AGE = 70.0;

    private final double x;
    private final double y;
    private final int points;
    private double age;

    public ScorePopup(double x, double y, int points) {
        this.x = x;
        this.y = y;
        this.points = points;
        this.age = 0.0;
    }

    public static ScorePopup atCell(int col, int row, int points) {
        return new ScorePopup(col * CELL + CELL / 2.0, row * CELL + CELL / 2.0, points);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public int points() {
        return points;
    }

    /**
     * Avanza la edad del popup y devuelve true si ha superado su vida útil y debe eliminarse.
     */
    public boolean advanceAndIsExpired(double dt) {
        age += dt * 60;
        return age > MAX_AGE;
    }

    public double alpha() {
        return Math.max(0.0, Math.min(1.0, (MAX_AGE - age) / MAX_AGE));
    }

    public double renderY() {
        return y - age / 3.0;
    }
}
