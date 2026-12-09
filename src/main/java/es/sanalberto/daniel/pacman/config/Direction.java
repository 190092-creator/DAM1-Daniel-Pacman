package es.sanalberto.daniel.pacman.config;

/**
 * [Módulo: Configuración / Direcciones]
 * Direcciones cardinales de movimiento en la rejilla del tablero.
 */
public enum Direction {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1),
    NONE(0, 0);

    private final int dRow;
    private final int dCol;

    Direction(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    /**
     * Desplazamiento vertical en filas (-1, 0 o 1).
     */
    public int dRow() {
        return dRow;
    }

    /**
     * Desplazamiento horizontal en columnas (-1, 0 o 1).
     */
    public int dCol() {
        return dCol;
    }

    /**
     * Devuelve la dirección opuesta (giro de 180°) o NONE si no hay movimiento.
     */
    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            case NONE -> NONE;
        };
    }
}
