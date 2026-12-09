package es.sanalberto.daniel.pacman.map;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GridPoint;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

/**
 * [Módulo: Mapas / Pathfinding]
 * Precalcula mediante búsqueda en anchura (BFS) la distancia desde cada celda
 * hasta el punto de respawn de los fantasmas para el retorno directo en modo ojos.
 */
public final class GhostSpawnPathfinder {

    private final int[][] distToGhostSpawn;

    public GhostSpawnPathfinder(MazeBoard board) {
        int rows = board.rows();
        int cols = board.cols();
        this.distToGhostSpawn = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            Arrays.fill(this.distToGhostSpawn[r], Integer.MAX_VALUE);
        }

        GridPoint spawn = board.ghostSpawn();
        Queue<GridPoint> queue = new ArrayDeque<>();
        distToGhostSpawn[spawn.y()][spawn.x()] = 0;
        queue.add(spawn);

        while (!queue.isEmpty()) {
            GridPoint p = queue.poll();
            int currDist = distToGhostSpawn[p.y()][p.x()];

            for (Direction d : new Direction[]{Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT}) {
                int nr = p.y() + d.dRow();
                int nc = p.x() + d.dCol();

                if (board.isTunnelRow(p.y())) {
                    if (nc < 0) nc = cols - 1;
                    else if (nc >= cols) nc = 0;
                }

                if (board.inside(nr, nc)) {
                    // Los ojos pueden atravesar puertas ('-') pero nunca muros ('#')
                    if (board.isWalkable(nr, nc, true) && distToGhostSpawn[nr][nc] > currDist + 1) {
                        distToGhostSpawn[nr][nc] = currDist + 1;
                        queue.add(new GridPoint(nc, nr));
                    }
                }
            }
        }
    }

    /**
     * Devuelve la distancia BFS desde (r, c) al respawn, o Integer.MAX_VALUE si es inalcanzable.
     */
    public int distanceAt(int r, int c) {
        if (r < 0 || r >= distToGhostSpawn.length || c < 0 || c >= distToGhostSpawn[0].length) {
            return Integer.MAX_VALUE;
        }
        return distToGhostSpawn[r][c];
    }

    /**
     * Elige entre las direcciones candidatas la que acerca más al punto de respawn según el BFS
     * (con respaldo euclídeo si alguna celda no tuviera distancia calculada).
     */
    public Direction bestDirectionToSpawn(MazeBoard board, int r, int c, List<Direction> options) {
        Direction best = options.get(0);
        int minD = Integer.MAX_VALUE;
        int cols = board.cols();

        for (Direction d : options) {
            int nr = r + d.dRow();
            int nc = c + d.dCol();
            if (board.isTunnelRow(r)) {
                if (nc < 0) nc = cols - 1;
                else if (nc >= cols) nc = 0;
            }
            if (board.inside(nr, nc)) {
                int dVal = distToGhostSpawn[nr][nc];
                if (dVal < minD) {
                    minD = dVal;
                    best = d;
                }
            }
        }

        if (minD == Integer.MAX_VALUE) {
            GridPoint spawn = board.ghostSpawn();
            double minEuc = Double.MAX_VALUE;
            for (Direction d : options) {
                int nr = r + d.dRow();
                int nc = c + d.dCol();
                double euc = Math.hypot(nc - spawn.x(), nr - spawn.y());
                if (euc < minEuc) {
                    minEuc = euc;
                    best = d;
                }
            }
        }
        return best;
    }
}
