package es.sanalberto.daniel.pacman.model;

/**
 * [Módulo: Modelo / Fantasmas]
 * Estados de ciclo de vida de un fantasma dentro y fuera de la casa de respawn.
 */
public enum GhostBehaviorState {
    /** Dentro de la casa/respawn esperando su turno de salida escalonada (modo 0). */
    IN_HOUSE,
    /** Saliendo de la casa a través de la puerta hacia el laberinto (modo 1). */
    EXITING_HOUSE,
    /** Activo en el laberinto persiguiendo, dispersándose o huyendo (modo 2). */
    ROAMING,
    /** Comido por Pac-Man: solo ojos regresando directo al respawn (modo 3). */
    RETURNING_EYES
}
