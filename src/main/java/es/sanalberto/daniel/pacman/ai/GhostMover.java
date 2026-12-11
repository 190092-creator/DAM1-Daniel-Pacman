package es.sanalberto.daniel.pacman.ai;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GameConfig;
import es.sanalberto.daniel.pacman.config.GridPoint;
import es.sanalberto.daniel.pacman.map.GhostSpawnPathfinder;
import es.sanalberto.daniel.pacman.map.MazeBoard;
import es.sanalberto.daniel.pacman.model.Ghost;
import es.sanalberto.daniel.pacman.model.GhostBehaviorState;
import es.sanalberto.daniel.pacman.model.PacManEntity;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;
import static es.sanalberto.daniel.pacman.config.GameConfig.PAC_BASE;

/**
 * [Módulo: IA / Movimiento de Fantasmas]
 * Calcula la velocidad dinámica y ejecuta el desplazamiento continuo de cada fantasma
 * respetando la casa de respawn, las puertas, los muros y los túneles.
 */
public final class GhostMover {

    private final GhostAI ghostAI;

    public GhostMover() {
        this(new GhostAI());
    }

    public GhostMover(GhostAI ghostAI) {
        this.ghostAI = ghostAI;
    }

    public GhostAI ai() {
        return ghostAI;
    }

    /**
     * Invierte la dirección de todos los fantasmas activos fuera de la casa al cambiar de fase scatter/chase.
     */
    public void reverseAllRoaming(Ghost[] ghosts) {
        for (Ghost g : ghosts) {
            g.reverseIfRoaming();
        }
    }

    /**
     * Calcula la velocidad y mueve al fantasma indicado según su estado actual.
     */
    public void move(
            Ghost g,
            MazeBoard board,
            GhostSpawnPathfinder pathfinder,
            PacManEntity pacMan,
            Ghost blinky,
            int levelIdx,
            boolean powerActive,
            boolean globalChase,
            double dt
    ) {
        double pacSpeed = PAC_BASE + levelIdx * 8;
        GhostBehaviorState mode = g.behaviorState();

        double speed;
        if (mode == GhostBehaviorState.RETURNING_EYES) {
            speed = Math.max(pacSpeed * 1.8, 220.0);
        } else if (mode == GhostBehaviorState.ROAMING) {
            if (g.isFrightened() && !g.isImmuneToPower()) {
                double ratio = GameConfig.getFrightenedRatio(levelIdx);
                speed = pacSpeed * ratio;
            } else {
                speed = pacSpeed + 1.0;
            }
        } else {
            speed = (pacSpeed + 1.0) * 0.8;
        }

        if (inTunnelRow(g, board)) {
            speed *= 0.6;
        }

        GridPoint ghostSpawnPoint = board.ghostSpawn();
        int rows = board.rows();
        int cols = board.cols();

        // Modo 0: en el centro/respawn esperando su turno de salida escalonada
        if (mode == GhostBehaviorState.IN_HOUSE) {
            g.addHouseTime(dt);
            double newY = g.y() + (g.dir() == Direction.UP ? -1 : 1) * (pacSpeed * 0.5) * dt;
            g.setY(newY);
            double cy = ghostSpawnPoint.y() * CELL + CELL / 2.0;
            if (g.dir() == Direction.UP && newY <= cy - 3) g.setDir(Direction.DOWN);
            if (g.dir() == Direction.DOWN && newY >= cy + 3) g.setDir(Direction.UP);

            if (g.houseTime() > g.index() * 1.8) {
                g.setBehaviorState(GhostBehaviorState.EXITING_HOUSE);
                g.setDir(Direction.UP);
            }
            return;
        }

        // Modo 1: salir de la casa a través de la puerta hacia el laberinto
        if (mode == GhostBehaviorState.EXITING_HOUSE) {
            GridPoint door = board.doorCenter();
            if (door != null) {
                double doorX = door.x() * CELL + CELL / 2.0;
                double exitY = (door.y() - 1) * CELL + CELL / 2.0;

                if (Math.abs(g.x() - doorX) > 0.8) {
                    double step = Math.min(speed * dt, Math.abs(g.x() - doorX));
                    double nextX = g.x() + (g.x() < doorX ? 1 : -1) * step;
                    g.setX(nextX);
                    g.setDir((nextX < doorX) ? Direction.RIGHT : Direction.LEFT);
                    return;
                } else {
                    g.setX(doorX);
                    g.setDir(Direction.UP);
                    double nextY = g.y() - speed * dt;
                    g.setY(nextY);
                    if (nextY <= exitY) {
                        g.setY(exitY);
                        g.setBehaviorState(GhostBehaviorState.ROAMING);
                        ghostAI.chooseDirection(g, door.y() - 1, door.x(), false, board, pathfinder, pacMan, blinky, globalChase);
                    }
                    return;
                }
            } else {
                g.setBehaviorState(GhostBehaviorState.ROAMING);
            }
        }

        // Modo 3: Ojos regresando al respawn
        if (g.behaviorState() == GhostBehaviorState.RETURNING_EYES) {
            double distToRespawn = Math.hypot(
                    g.x() - (ghostSpawnPoint.x() * CELL + CELL / 2.0),
                    g.y() - (ghostSpawnPoint.y() * CELL + CELL / 2.0)
            );
            if (distToRespawn < CELL * 0.75) {
                g.arriveAtRespawn(ghostSpawnPoint, powerActive);
                return;
            }
        }

        // Modos 2 y 3: Hitbox estricto contra paredes ('#'), solo permitiendo puerta ('-') si es modo 3
        boolean throughDoor = (g.behaviorState() == GhostBehaviorState.RETURNING_EYES);
        double remaining = speed * dt;
        int maxSteps = 10;

        while (remaining > 0.0001 && maxSteps-- > 0 && g.dir() != Direction.NONE) {
            int curC = (int) Math.round((g.x() - CELL / 2.0) / CELL);
            int curR = (int) Math.round((g.y() - CELL / 2.0) / CELL);
            if (board.isTunnelRow(curR)) {
                if (curC < 0) curC = cols - 1;
                else if (curC >= cols) curC = 0;
            } else {
                curC = Math.max(0, Math.min(cols - 1, curC));
                curR = Math.max(0, Math.min(rows - 1, curR));
            }

            double centerX = curC * CELL + CELL / 2.0;
            double centerY = curR * CELL + CELL / 2.0;

            Direction dir = g.dir();
            if (dir.dCol() != 0) {
                g.setY(centerY);
            } else if (dir.dRow() != 0) {
                g.setX(centerX);
            }

            double toCenter = (centerX - g.x()) * dir.dCol() + (centerY - g.y()) * dir.dRow();
            if (toCenter > 0.001) {
                double step = Math.min(remaining, toCenter);
                g.setX(g.x() + dir.dCol() * step);
                g.setY(g.y() + dir.dRow() * step);
                remaining -= step;
                if (step >= toCenter) {
                    g.setX(centerX);
                    g.setY(centerY);
                    if (g.behaviorState() == GhostBehaviorState.RETURNING_EYES) {
                        double dRespawn = Math.hypot(
                                g.x() - (ghostSpawnPoint.x() * CELL + CELL / 2.0),
                                g.y() - (ghostSpawnPoint.y() * CELL + CELL / 2.0)
                        );
                        if (dRespawn < CELL * 0.75) {
                            g.arriveAtRespawn(ghostSpawnPoint, powerActive);
                            return;
                        }
                    }
                    ghostAI.chooseDirection(g, curR, curC, throughDoor, board, pathfinder, pacMan, blinky, globalChase);
                }
            } else {
                int nextR = curR + dir.dRow();
                int nextC = curC + dir.dCol();
                if (board.isTunnelRow(curR)) {
                    if (nextC < 0) nextC = cols - 1;
                    else if (nextC >= cols) nextC = 0;
                }

                boolean wallAhead = !board.isWalkable(nextR, nextC, throughDoor);
                if (wallAhead) {
                    g.setX(centerX);
                    g.setY(centerY);
                    ghostAI.chooseDirection(g, curR, curC, throughDoor, board, pathfinder, pacMan, blinky, globalChase);
                    int testR = curR + g.dir().dRow();
                    int testC = curC + g.dir().dCol();
                    if (board.isTunnelRow(curR)) {
                        if (testC < 0) testC = cols - 1;
                        else if (testC >= cols) testC = 0;
                    }
                    if (!board.isWalkable(testR, testC, throughDoor)) {
                        break;
                    }
                    continue;
                } else {
                    double nextCenterX = nextC * CELL + CELL / 2.0;
                    double nextCenterY = nextR * CELL + CELL / 2.0;
                    double distToNext = (nextCenterX - g.x()) * dir.dCol() + (nextCenterY - g.y()) * dir.dRow();
                    double step = Math.min(remaining, distToNext);
                    g.setX(g.x() + dir.dCol() * step);
                    g.setY(g.y() + dir.dRow() * step);
                    remaining -= step;
                    if (step >= distToNext) {
                        g.setX(nextCenterX);
                        g.setY(nextCenterY);
                        if (g.behaviorState() == GhostBehaviorState.RETURNING_EYES) {
                            double dRespawn = Math.hypot(
                                    g.x() - (ghostSpawnPoint.x() * CELL + CELL / 2.0),
                                    g.y() - (ghostSpawnPoint.y() * CELL + CELL / 2.0)
                            );
                            if (dRespawn < CELL * 0.75) {
                                g.arriveAtRespawn(ghostSpawnPoint, powerActive);
                                return;
                            }
                        }
                        ghostAI.chooseDirection(g, nextR, nextC, throughDoor, board, pathfinder, pacMan, blinky, globalChase);
                    }
                }
            }

            // Efecto túnel seguro y límites exteriores impenetrables
            int currentRow = (int) Math.floor(g.y() / CELL);
            if (board.isTunnelRow(currentRow)) {
                if (g.x() < -CELL / 2.0) g.setX(cols * CELL + CELL / 2.0 - 1);
                else if (g.x() > cols * CELL + CELL / 2.0) g.setX(-CELL / 2.0 + 1);
            } else {
                g.setX(Math.max(CELL / 2.0, Math.min(cols * CELL - CELL / 2.0, g.x())));
                g.setY(Math.max(CELL / 2.0, Math.min(rows * CELL - CELL / 2.0, g.y())));
            }
        }
    }

    private boolean inTunnelRow(Ghost g, MazeBoard board) {
        int r = (int) (g.y() / CELL);
        return board.isTunnelRow(r);
    }
}
