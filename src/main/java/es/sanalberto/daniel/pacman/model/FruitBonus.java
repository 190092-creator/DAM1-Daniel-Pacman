package es.sanalberto.daniel.pacman.model;

import es.sanalberto.daniel.pacman.config.GridPoint;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;
import static es.sanalberto.daniel.pacman.config.GameConfig.FRUIT_INTERVAL;
import static es.sanalberto.daniel.pacman.config.GameConfig.FRUIT_LIFE;

/**
 * [Módulo: Modelo / Bonificaciones]
 * Gestiona el ciclo de aparición, visibilidad y recogida de la fruta extra (+100).
 */
public final class FruitBonus {

    private GridPoint cell;
    private boolean visible;
    private double spawnClockMs;
    private double remainingLifeMs;

    public GridPoint cell() {
        return cell;
    }

    public boolean isVisible() {
        return visible;
    }

    public double remainingLifeMs() {
        return remainingLifeMs;
    }

    /**
     * Reinicia el temporizador y fija la casilla de aparición para un nivel nuevo.
     */
    public void resetForLevel(GridPoint cell) {
        this.cell = cell;
        this.visible = false;
        this.spawnClockMs = 0;
        this.remainingLifeMs = 0;
    }

    /**
     * Actualiza los temporizadores de aparición y duración de la fruta.
     */
    public void update(double dt) {
        spawnClockMs += dt * 1000;
        if (!visible && spawnClockMs >= FRUIT_INTERVAL && cell != null) {
            visible = true;
            remainingLifeMs = FRUIT_LIFE;
            spawnClockMs = 0;
        } else if (visible) {
            remainingLifeMs -= dt * 1000;
            if (remainingLifeMs <= 0) {
                visible = false;
            }
        }
    }

    /**
     * Comprueba si Pac-Man recoge la fruta activa y la oculta en caso afirmativo.
     */
    public boolean tryCollect(double pacX, double pacY, int pacRow, int pacCol) {
        if (!visible || cell == null || pacRow != cell.y() || pacCol != cell.x()) {
            return false;
        }
        double dist = Math.hypot(pacX - (cell.x() * CELL + CELL / 2.0), pacY - (cell.y() * CELL + CELL / 2.0));
        if (dist < CELL * 0.7) {
            visible = false;
            return true;
        }
        return false;
    }
}
