package util;

import java.util.Random;

/**
 * Encapsulation de {@link Random}.
 *
 * <p>Le constructeur avec graine est important pour les tests :
 * il rend les dégâts aléatoires reproductibles.</p>
 */
public class Hasard {

    private final Random random;

    /** Constructeur utilisé par le jeu : aléatoire réel. */
    public Hasard() {
        this.random = new Random();
    }

    /**
     * Constructeur utilisé par les tests : suite aléatoire déterministe.
     *
     * @param graine graine du générateur
     */
    public Hasard(long graine) {
        this.random = new Random(graine);
    }

    /**
     * Retourne un entier compris entre min et max inclus.
     *
     * @param min borne inférieure incluse
     * @param max borne supérieure incluse
     * @return valeur aléatoire
     */
    public int entre(int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("La borne min doit etre inferieure ou egale a la borne max.");
        }
        return random.nextInt(max - min + 1) + min;
    }

    /**
     * Retourne {@code true} avec une probabilité donnée.
     *
     * @param seuil probabilité comprise entre 0.0 et 1.0
     * @return tirage aléatoire
     */
    public boolean probabilite(double seuil) {
        if (seuil < 0.0 || seuil > 1.0) {
            throw new IllegalArgumentException("La probabilite doit etre comprise entre 0.0 et 1.0.");
        }
        return random.nextDouble() < seuil;
    }
}
