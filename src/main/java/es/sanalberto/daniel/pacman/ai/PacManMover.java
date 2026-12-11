package es.sanalberto.daniel.pacman.ai;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.map.MazeBoard;
import es.sanalberto.daniel.pacman.model.PacManEntity;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;
import static es.sanalberto.daniel.pacman.config.GameConfig.PAC_BASE;

/**
 * [Módulo: IA / Jugador]
 * Gestiona los giros en cola, el desplazamiento continuo con colisión estricta en muros
 * y el cruce por túneles laterales para Pac-Man.
 */
public final class PacManMover {

    public void move(PacManEntity pacMan, MazeBoard board, int levelIdx, double dt) {
        double speed = PAC_BASE + levelIdx * 8;
        double pacX = pacMan.x();
        double pacY = pacMan.y();
        Direction pacDir = pacMan.dir();
        Direction pacQueued = pacMan.queuedDir();

        // 1. Intentar girar o cambiar de sentido hacia pacQueued
        if (pacQueued != Direction.NONE && pacQueued != pacDir) {
            if (pacQueued == pacDir.opposite()) {
                // Giro de 180°: inmediato sin necesidad de llegar a la intersección
                pacDir = pacQueued;
                pacMan.setDir(pacDir);
                pacMan.setLastDir(pacDir);
            } else {
                // Giro perpendicular: solo si la celda objetivo es transitable y está alineado al pasillo
                int curC = (int) Math.round((pacX - CELL / 2.0) / CELL);
                int curR = (int) Math.round((pacY - CELL / 2.0) / CELL);
                double targetX = curC * CELL + CELL / 2.0;
                double targetY = curR * CELL + CELL / 2.0;

                int nextR = curR + pacQueued.dRow();
                int nextC = curC + pacQueued.dCol();

                boolean pathOpen = board.isWalkable(nextR, nextC, false);
                boolean aligned = (pacQueued.dCol() != 0)
                        ? Math.abs(pacY - targetY) < 6.0
                        : Math.abs(pacX - targetX) < 6.0;

                if (pathOpen && aligned) {
                    pacDir = pacQueued;
                    pacMan.setDir(pacDir);
                    pacMan.setLastDir(pacDir);
                    // Centrar firmemente en el eje perpendicular para no chocar ni salirse
                    if (pacDir.dCol() != 0) pacY = targetY;
                    else pacX = targetX;
                }
            }
        }

        if (pacDir == Direction.NONE) {
            pacMan.setX(pacX);
            pacMan.setY(pacY);
            return;
        }

        int rows = board.rows();
        int cols = board.cols();
        double remaining = speed * dt;
        while (remaining > 0.0001 && pacDir != Direction.NONE) {
            int curC = (int) Math.round((pacX - CELL / 2.0) / CELL);
            int curR = (int) Math.round((pacY - CELL / 2.0) / CELL);
            double targetX = curC * CELL + CELL / 2.0;
            double targetY = curR * CELL + CELL / 2.0;

            int nextR = curR + pacDir.dRow();
            int nextC = curC + pacDir.dCol();
            boolean wallAhead = !board.isWalkable(nextR, nextC, false);

            if (wallAhead) {
                // Hay muro adelante: no se puede pasar del centro de la celda actual (hitbox estricto)
                double distToStop = (pacDir.dCol() != 0)
                        ? (targetX - pacX) * pacDir.dCol()
                        : (targetY - pacY) * pacDir.dRow();

                if (distToStop <= 0.001) {
                    pacX = targetX;
                    pacY = targetY;
                    pacDir = Direction.NONE;
                    break;
                }
                double step = Math.min(remaining, distToStop);
                pacX += pacDir.dCol() * step;
                pacY += pacDir.dRow() * step;
                remaining -= step;
                if (step >= distToStop) {
                    pacX = targetX;
                    pacY = targetY;
                    pacDir = Direction.NONE;
                    break;
                }
            } else {
                // Camino libre: avanzar hacia el centro de la siguiente celda
                double distToNext = (pacDir.dCol() != 0)
                        ? ((targetX + pacDir.dCol() * CELL) - pacX) * pacDir.dCol()
                        : ((targetY + pacDir.dRow() * CELL) - pacY) * pacDir.dRow();

                double step = Math.min(remaining, Math.max(0.1, distToNext));
                pacX += pacDir.dCol() * step;
                pacY += pacDir.dRow() * step;
                remaining -= step;
            }

            // Efecto túnel seguro
            int currentRow = (int) Math.floor(pacY / CELL);
            if (board.isTunnelRow(currentRow)) {
                if (pacX < -CELL / 2.0) pacX = cols * CELL + CELL / 2.0 - 1;
                else if (pacX > cols * CELL + CELL / 2.0) pacX = -CELL / 2.0 + 1;
            } else {
                // Pared exterior impenetrable: Pac-Man nunca se puede salir del mapa
                pacX = Math.max(CELL / 2.0, Math.min(cols * CELL - CELL / 2.0, pacX));
                pacY = Math.max(CELL / 2.0, Math.min(rows * CELL - CELL / 2.0, pacY));
            }
        }
        pacMan.setX(pacX);
        pacMan.setY(pacY);
        pacMan.setDir(pacDir);
    }
}
