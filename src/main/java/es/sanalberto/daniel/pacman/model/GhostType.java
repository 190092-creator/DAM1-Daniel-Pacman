package es.sanalberto.daniel.pacman.model;

/**
 * [Módulo: Modelo / Fantasmas]
 * Identidad y personalidad de cada uno de los cuatro fantasmas clásicos.
 */
public enum GhostType {
    BLINKY(0),
    PINKY(1),
    INKY(2),
    CLYDE(3);

    private final int index;

    GhostType(int index) {
        this.index = index;
    }

    public int index() {
        return index;
    }

    public static GhostType fromIndex(int index) {
        return switch (index) {
            case 0 -> BLINKY;
            case 1 -> PINKY;
            case 2 -> INKY;
            default -> CLYDE;
        };
    }
}
