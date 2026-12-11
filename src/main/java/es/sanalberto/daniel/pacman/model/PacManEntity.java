package es.sanalberto.daniel.pacman.model;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GridPoint;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;

/**
 * [Módulo: Modelo / Jugador]
 * Estado mutable de la entidad Pac-Man: posición, dirección, cola de giro,
 * animación de boca, protección de respawn y animación de muerte.
 */
public final class PacManEntity {

    private double x;
    private double y;
    private Direction dir = Direction.NONE;
    private Direction queuedDir = Direction.NONE;
    private Direction lastDir = Direction.RIGHT;
    private double mouthTimer = 0.0;
    private double spawnGrace = 0.0;
    private int deathAnimTicks = 0;

    public double x() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double y() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public Direction dir() {
        return dir;
    }

    public void setDir(Direction dir) {
        this.dir = dir;
    }

    public Direction queuedDir() {
        return queuedDir;
    }

    public void setQueuedDir(Direction queuedDir) {
        this.queuedDir = queuedDir;
    }

    public Direction lastDir() {
        return lastDir;
    }

    public void setLastDir(Direction lastDir) {
        this.lastDir = lastDir;
    }

    public double mouthTimer() {
        return mouthTimer;
    }

    public double spawnGrace() {
        return spawnGrace;
    }

    public void setSpawnGrace(double spawnGrace) {
        this.spawnGrace = spawnGrace;
    }

    public int deathAnimTicks() {
        return deathAnimTicks;
    }

    public void setDeathAnimTicks(int deathAnimTicks) {
        this.deathAnimTicks = deathAnimTicks;
    }

    /**
     * Dirección hacia la que mira actualmente Pac-Man (o la última usada si está detenido).
     */
    public Direction facingDirection() {
        return (dir != Direction.NONE) ? dir : lastDir;
    }

    /**
     * Reinicia por completo a Pac-Man en su celda de spawn al comenzar un nivel.
     */
    public void resetForLevel(GridPoint spawn) {
        placeAtSpawn(spawn);
        deathAnimTicks = 0;
        spawnGrace = 0.0;
        mouthTimer = 0.0;
    }

    /**
     * Reposiciona a Pac-Man tras perder una vida otorgando protección temporal.
     */
    public void respawnAfterLifeLoss(GridPoint spawn) {
        placeAtSpawn(spawn);
        spawnGrace = 1.5;
    }

    private void placeAtSpawn(GridPoint spawn) {
        this.x = spawn.x() * CELL + CELL / 2.0;
        this.y = spawn.y() * CELL + CELL / 2.0;
        this.dir = Direction.NONE;
        this.queuedDir = Direction.NONE;
        this.lastDir = Direction.RIGHT;
    }

    /**
     * Avanza los temporizadores continuos de animación de boca y protección tras respawn.
     */
    public void advanceTimers(double dt) {
        mouthTimer += dt;
        if (spawnGrace > 0) {
            spawnGrace -= dt;
        }
    }

    /**
     * Avanza un paso de la animación de muerte cuando el juego está en GAME_OVER.
     */
    public void tickDeathAnimation() {
        if (deathAnimTicks > 0) {
            deathAnimTicks--;
        }
    }
}
