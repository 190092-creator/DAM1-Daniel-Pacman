package es.sanalberto.daniel.pacman.map;

import es.sanalberto.daniel.pacman.config.Direction;
import es.sanalberto.daniel.pacman.config.GridPoint;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

/**
 * [Módulo: Mapas / Tablero]
 * Representa la rejilla de un nivel cargado: muros, puerta, puntos, túneles, spawns y fruta.
 */
public final class MazeBoard {

    private final char[][] grid;
    private final int rows;
    private final int cols;
    private final GridPoint pacSpawn;
    private final GridPoint ghostSpawn;
    private final GridPoint doorCenter;
    private final GridPoint fruitCell;
    private final GridPoint[] scatterCorners;
    private int dotsLeft;

    private MazeBoard(
            char[][] grid,
            int rows,
            int cols,
            GridPoint pacSpawn,
            GridPoint ghostSpawn,
            GridPoint doorCenter,
            GridPoint fruitCell,
            GridPoint[] scatterCorners,
            int dotsLeft
    ) {
        this.grid = grid;
        this.rows = rows;
        this.cols = cols;
        this.pacSpawn = pacSpawn;
        this.ghostSpawn = ghostSpawn;
        this.doorCenter = doorCenter;
        this.fruitCell = fruitCell;
        this.scatterCorners = scatterCorners;
        this.dotsLeft = dotsLeft;
    }

    /**
     * Construye el tablero para el nivel indicado desde {@link MazeCatalog}.
     */
    public static MazeBoard fromLevel(int levelIndex) {
        return fromRaw(MazeCatalog.getMaze(levelIndex));
    }

    /**
     * Construye un tablero a partir de las líneas ASCII de un laberinto, ubica spawns,
     * rellena los pasillos accesibles con puntos y determina la posición de la fruta extra.
     */
    public static MazeBoard fromRaw(String[] raw) {
        int rows = raw.length;
        int cols = Arrays.stream(raw).mapToInt(String::length).max().orElse(0);
        char[][] grid = new char[rows][cols];

        GridPoint pacSpawn = null;
        GridPoint fruitCell = null;
        List<GridPoint> gSpawn = new ArrayList<>();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char ch = c < raw[r].length() ? raw[r].charAt(c) : '#';
                switch (ch) {
                    case 'P' -> {
                        pacSpawn = new GridPoint(c, r);
                        ch = ' ';
                    }
                    case 'G' -> {
                        gSpawn.add(new GridPoint(c, r));
                        ch = ' ';
                    }
                    case 'T' -> {
                        fruitCell = new GridPoint(c, r);
                        ch = ' ';
                    }
                    default -> {
                    }
                }
                grid[r][c] = ch;
            }
        }
        if (pacSpawn == null) {
            pacSpawn = new GridPoint(1, 1);
        }

        GridPoint door = findDoorCenter(grid, rows, cols);
        GridPoint ghostSpawnPoint;
        if (!gSpawn.isEmpty()) {
            int sumX = 0, sumY = 0;
            for (GridPoint p : gSpawn) {
                sumX += p.x();
                sumY += p.y();
            }
            ghostSpawnPoint = new GridPoint(sumX / gSpawn.size(), sumY / gSpawn.size());
        } else if (door != null) {
            ghostSpawnPoint = new GridPoint(door.x(), door.y() + 2);
        } else {
            ghostSpawnPoint = new GridPoint(cols / 2, rows / 2);
        }

        // Rellenar pasillos accesibles con bolas normales '.'
        boolean[][] visited = new boolean[rows][cols];
        Queue<GridPoint> q = new ArrayDeque<>();
        q.add(pacSpawn);
        visited[pacSpawn.y()][pacSpawn.x()] = true;

        while (!q.isEmpty()) {
            GridPoint p = q.poll();
            for (Direction d : new Direction[]{Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT}) {
                int nr = p.y() + d.dRow();
                int nc = p.x() + d.dCol();
                if (isTunnelRow(grid, rows, cols, p.y())) {
                    if (nc < 0) nc = cols - 1;
                    else if (nc >= cols) nc = 0;
                }
                if (inside(rows, cols, nr, nc) && !visited[nr][nc]) {
                    char cChar = grid[nr][nc];
                    if (cChar != '#' && cChar != '-') {
                        visited[nr][nc] = true;
                        q.add(new GridPoint(nc, nr));
                        if (cChar == ' '
                                && !(nc == pacSpawn.x() && nr == pacSpawn.y())
                                && (fruitCell == null || !(nc == fruitCell.x() && nr == fruitCell.y()))) {
                            grid[nr][nc] = '.';
                        }
                    }
                }
            }
        }

        int dotsLeft = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char ch = grid[r][c];
                if (ch == '.' || ch == 'o') {
                    dotsLeft++;
                }
            }
        }

        // Fruta extra (+100) bajo la casa de fantasmas en casilla accesible
        if (fruitCell == null) {
            GridPoint doorPoint = (door != null) ? door : ghostSpawnPoint;
            int startR = doorPoint.y() + 4;
            outer:
            for (int r = startR; r < rows; r++) {
                for (int d = 0; d < cols; d++) {
                    int c1 = doorPoint.x() + d;
                    int c2 = doorPoint.x() - d;
                    if (inside(rows, cols, r, c1) && visited[r][c1]) {
                        fruitCell = new GridPoint(c1, r);
                        break outer;
                    }
                    if (inside(rows, cols, r, c2) && visited[r][c2]) {
                        fruitCell = new GridPoint(c2, r);
                        break outer;
                    }
                }
            }
            if (fruitCell == null) {
                double minD = Double.MAX_VALUE;
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (visited[r][c]) {
                            double dist = Math.hypot(c - doorPoint.x(), r - doorPoint.y());
                            if (dist < minD) {
                                minD = dist;
                                fruitCell = new GridPoint(c, r);
                            }
                        }
                    }
                }
            }
        }

        GridPoint[] corners = {
                new GridPoint(1, 1),
                new GridPoint(cols - 2, 1),
                new GridPoint(1, rows - 2),
                new GridPoint(cols - 2, rows - 2)
        };

        return new MazeBoard(
                grid,
                rows,
                cols,
                pacSpawn,
                ghostSpawnPoint,
                door,
                fruitCell,
                corners,
                dotsLeft
        );
    }

    private static GridPoint findDoorCenter(char[][] grid, int rows, int cols) {
        int count = 0;
        int sumC = 0;
        int doorR = -1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == '-') {
                    sumC += c;
                    doorR = r;
                    count++;
                }
            }
        }
        return count > 0 ? new GridPoint(sumC / count, doorR) : null;
    }

    private static boolean inside(int rows, int cols, int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    private static boolean isTunnelRow(char[][] grid, int rows, int cols, int r) {
        return r >= 0 && r < rows && grid[r][0] != '#' && grid[r][cols - 1] != '#';
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    public GridPoint pacSpawn() {
        return pacSpawn;
    }

    public GridPoint ghostSpawn() {
        return ghostSpawn;
    }

    public GridPoint doorCenter() {
        return doorCenter;
    }

    public GridPoint fruitCell() {
        return fruitCell;
    }

    public GridPoint[] scatterCorners() {
        return scatterCorners.clone();
    }

    public int dotsLeft() {
        return dotsLeft;
    }

    /**
     * Comprueba si las coordenadas (r, c) están dentro de los límites del tablero.
     */
    public boolean inside(int r, int c) {
        return inside(rows, cols, r, c);
    }

    /**
     * Indica si una fila tiene los extremos abiertos para funcionar como túnel lateral.
     */
    public boolean isTunnelRow(int r) {
        return isTunnelRow(grid, rows, cols, r);
    }

    /**
     * Comprueba si una celda del tablero es transitable.
     */
    public boolean isWalkable(int r, int c, boolean ghostThroughDoor) {
        if (r < 0 || r >= rows) return false;
        if (c < 0 || c >= cols) {
            return isTunnelRow(r);
        }
        char ch = grid[r][c];
        if (ch == '#') return false;
        return ch != '-' || ghostThroughDoor;
    }

    /**
     * Devuelve el carácter de la celda (r, c), o '#' si está fuera de límites.
     */
    public char cellAt(int r, int c) {
        return inside(r, c) ? grid[r][c] : '#';
    }

    /**
     * Consume el punto ('.') o bola de poder ('o') de la celda indicada y actualiza dotsLeft.
     *
     * @return '.' o 'o' si había un objeto consumible, o ' ' en caso contrario
     */
    public char consumeItemAt(int r, int c) {
        if (!inside(r, c)) return ' ';
        char ch = grid[r][c];
        if (ch == '.' || ch == 'o') {
            grid[r][c] = ' ';
            dotsLeft--;
            return ch;
        }
        return ' ';
    }
}
