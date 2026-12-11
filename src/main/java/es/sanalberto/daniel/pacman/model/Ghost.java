package es.sanalberto.daniel.pacman.model;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GridPoint;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;

/**
 * [Módulo: Modelo / Fantasmas]
 * Representa el estado completo de un fantasma individual (posición, dirección,
 * estado en casa/laberinto/ojos, vulnerabilidad e inmunidad tras respawn).
 */
public final class Ghost {

    private final GhostType type;
    private double x;
    private double y;
    private Direction dir = Direction.UP;
    private GhostBehaviorState behaviorState = GhostBehaviorState.IN_HOUSE;
    private boolean frightened;
    private boolean immuneToPower;
    private double houseTime;
    private GridPoint scatterTarget = new GridPoint(1, 1);

    public Ghost(GhostType type) {
        this.type = type;
    }

    public GhostType type() {
        return type;
    }

    public int index() {
        return type.index();
    }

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

    public GhostBehaviorState behaviorState() {
        return behaviorState;
    }

    public void setBehaviorState(GhostBehaviorState behaviorState) {
        this.behaviorState = behaviorState;
    }

    public boolean isFrightened() {
        return frightened;
    }

    public void setFrightened(boolean frightened) {
        this.frightened = frightened;
    }

    public boolean isImmuneToPower() {
        return immuneToPower;
    }

    public void setImmuneToPower(boolean immuneToPower) {
        this.immuneToPower = immuneToPower;
    }

    public double houseTime() {
        return houseTime;
    }

    public void addHouseTime(double dt) {
        this.houseTime += dt;
    }

    public GridPoint scatterTarget() {
        return scatterTarget;
    }

    public void setScatterTarget(GridPoint scatterTarget) {
        this.scatterTarget = scatterTarget;
    }

    /**
     * Indica si el fantasma está actualmente vulnerable y comestible por Pac-Man.
     */
    public boolean isVulnerable() {
        return behaviorState == GhostBehaviorState.ROAMING && frightened && !immuneToPower;
    }

    /**
     * Reinicia al fantasma en el punto de respawn al comenzar el nivel.
     */
    public void resetToSpawn(GridPoint spawn) {
        this.x = spawn.x() * CELL + CELL / 2.0;
        this.y = spawn.y() * CELL + CELL / 2.0;
        this.behaviorState = GhostBehaviorState.IN_HOUSE;
        this.houseTime = 0;
        this.frightened = false;
        this.immuneToPower = false;
        this.dir = Direction.UP;
    }

    /**
     * Completa el regreso en modo ojos al punto de respawn y prepara la salida inmediata.
     */
    public void arriveAtRespawn(GridPoint spawn, boolean powerActive) {
        this.x = spawn.x() * CELL + CELL / 2.0;
        this.y = spawn.y() * CELL + CELL / 2.0;
        this.behaviorState = GhostBehaviorState.EXITING_HOUSE;
        this.frightened = false;
        this.dir = Direction.UP;
        if (powerActive) {
            this.immuneToPower = true;
        }
    }

    /**
     * Invierte la dirección del fantasma si está activo fuera de la casa.
     */
    public void reverseIfRoaming() {
        if (behaviorState == GhostBehaviorState.ROAMING) {
            dir = dir.opposite();
        }
    }
}
