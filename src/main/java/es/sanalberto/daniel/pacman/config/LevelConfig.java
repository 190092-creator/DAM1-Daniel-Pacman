package es.sanalberto.daniel.pacman.config;

/**
 * [Módulo: Configuración / Niveles]
 * Parámetros de dificultad y balance de un nivel concreto.
 *
 * @param name                 nombre visible en el HUD e introducción
 * @param ghostBaseSpeed       velocidad base de referencia de los fantasmas (px/s)
 * @param powerDurationSeconds duración del modo poder al comer una bola grande (s)
 * @param frightenedRatio      proporción de velocidad del fantasma asustado respecto a Pac-Man
 */
public record LevelConfig(
        String name,
        double ghostBaseSpeed,
        double powerDurationSeconds,
        double frightenedRatio
) {
}
