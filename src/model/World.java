package model;

/**
 * Dimensions logiques du monde simulé (1 unité = 1 pixel à l'affichage).
 * <p>
 * Abscisses : de 0 à {@code width} (gauche → droite), pour le ciel comme pour l'océan.
 * Profondeur des balises : de 0 (surface) à {@code depth} (fond).
 */
public record World(int width, int depth) {

    public World {
        if (width <= 0 || depth <= 0) {
            throw new IllegalArgumentException("Les dimensions du monde doivent être strictement positives");
        }
    }
}
