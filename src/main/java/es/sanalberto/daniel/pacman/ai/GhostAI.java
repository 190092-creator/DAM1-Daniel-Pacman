package es.sanalberto.daniel.pacman.ai;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GridPoint;
import es.sanalberto.daniel.pacman.map.GhostSpawnPathfinder;
import es.sanalberto.daniel.pacman.map.MazeBoard;
import es.sanalberto.daniel.pacman.model.Ghost;
import es.sanalberto.daniel.pacman.model.GhostBehaviorState;
import es.sanalberto.daniel.pacman.model.PacManEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static es.sanalberto.daniel.pacman.config.GameConfig.CELL;

/**
 * [Módulo: IA / Fantasmas]
 * Decide la dirección de cada fantasma en intersecciones según su estado
 * (BFS para ojos, huida en modo vulnerable, o targeting clásico Blinky/Pinky/Inky/Clyde).
 */
public final class GhostAI {

    private final Random random;

    public GhostAI() {
        this(new Random());
    }

    public GhostAI(Random random) {
        this.random = random;
    }

    /**
     * Elige la siguiente dirección válida del fantasma en la celda (r, c).
     */
    public void chooseDirection(
            Ghost g,
            int r,
            int c,
            boolean throughDoor,
            MazeBoard board,
            GhostSpawnPathfinder pathfinder,
            PacManEntity pacMan,
            Ghost blinky,
            boolean globalChase
    ) {
        List<Direction> opts = new ArrayList<>();
        boolean isEyes = (g.behaviorState() == GhostBehaviorState.RETURNING_EYES);
        for (Direction d : Direction.values()) {
            if (d == Direction.NONE) continue;
            // Los ojos volviendo al punto de respawn pueden girar 180° si es el camino más corto
            if (!isEyes && d == g.dir().opposite()) continue;
            int nr = r + d.dRow(), nc = c + d.dCol();
            if (!board.inside(nr, nc)) {
                if (board.isTunnelRow(r) && (d == Direction.LEFT || d == Direction.RIGHT)) opts.add(d);
                continue;
            }
            if (board.isWalkable(nr, nc, throughDoor)) opts.add(d);
        }
        if (opts.isEmpty()) {
            Direction opp = g.dir().opposite();
            int nr = r + opp.dRow(), nc = c + opp.dCol();
            if (board.isWalkable(nr, nc, throughDoor)
                    || (board.isTunnelRow(r) && (opp == Direction.LEFT || opp == Direction.RIGHT))) {
                g.setDir(opp);
            } else {
                for (Direction d : Direction.values()) {
                    if (d == Direction.NONE) continue;
                    int dnr = r + d.dRow(), dnc = c + d.dCol();
                    if (board.isWalkable(dnr, dnc, throughDoor)) {
                        g.setDir(d);
                        break;
                    }
                }
            }
            return;
        }

        Direction best;
        if (isEyes) {
            // Ojos: van DIRECTOS al centro/punto de respawn siguiendo el camino BFS más corto
            g.setDir(pathfinder.bestDirectionToSpawn(board, r, c, opts));
            return;
        } else if (g.isVulnerable()) {
            // Huir de Pac-Man (solo si está asustado y no es inmune)
            best = opts.get(random.nextInt(opts.size()));
            double bd = -1;
            for (Direction d : opts) {
                int nr = r + d.dRow(), nc = c + d.dCol();
                double dist = Math.hypot(nc * CELL - pacMan.x(), nr * CELL - pacMan.y());
                if (dist > bd) {
                    bd = dist;
                    best = d;
                }
            }
        } else {
            // Modo normal scatter / chase
            int[] t = computeTargetCell(g, pacMan, blinky, globalChase);
            best = bestToward(opts, r, c, t[0], t[1]);
        }
        g.setDir(best);
    }

    /**
     * Calcula la celda objetivo {fila, columna} de un fantasma según su personalidad o su esquina scatter.
     */
    public int[] computeTargetCell(Ghost g, PacManEntity pacMan, Ghost blinky, boolean globalChase) {
        if (!globalChase) {
            GridPoint scatter = g.scatterTarget();
            return new int[]{scatter.y(), scatter.x()};
        }
        int pr = (int) (pacMan.y() / CELL), pc = (int) (pacMan.x() / CELL);
        Direction pacDir = pacMan.dir();
        return switch (g.type()) {
            case BLINKY -> new int[]{pr, pc};                                            // Blinky: directo
            case PINKY -> new int[]{pr + pacDir.dRow() * 4, pc + pacDir.dCol() * 4};     // Pinky: emboscada
            case INKY -> new int[]{pr + pacDir.dRow() * 2 - ((int) (blinky.y() / CELL) - pr),
                    pc + pacDir.dCol() * 2 - ((int) (blinky.x() / CELL) - pc)};         // Inky: vector doble
            case CLYDE -> {                                                              // Clyde: tímido
                double d = Math.hypot((g.x() / CELL) - pc, (g.y() / CELL) - pr);
                GridPoint scatter = g.scatterTarget();
                yield d > 8 ? new int[]{pr, pc} : new int[]{scatter.y(), scatter.x()};
            }
        };
    }

    /**
     * Selecciona entre las direcciones candidatas la que minimiza la distancia euclídea al cuadrado hasta el objetivo.
     */
    private Direction bestToward(List<Direction> opts, int r, int c, int tr, int tc) {
        Direction best = opts.get(0);
        double bd = Double.MAX_VALUE;
        for (Direction d : opts) {
            int nr = r + d.dRow(), nc = c + d.dCol();
            double dist = (nr - tr) * (nr - tr) + (nc - tc) * (nc - tc);
            if (dist < bd) {
                bd = dist;
                best = d;
            }
        }
        return best;
    }
}
