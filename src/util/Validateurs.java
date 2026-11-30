package util;

/**
 * Petites validations partagées par le modèle et l'interface console.
 *
 * <p>Elles lèvent {@code IllegalArgumentException} : la classe appelante
 * décide ensuite d'afficher un message ou de relancer une saisie.</p>
 */
public final class Validateurs {

    /**
     * Vérifie qu'une chaîne contient au moins un caractère non blanc.
     *
     * @param valeur chaîne à valider
     * @return chaîne nettoyée (espaces de début/fin supprimés)
     */
    public static String texteObligatoire(String valeur) {
        if (valeur == null || valeur.trim().isEmpty()) {
            throw new IllegalArgumentException("Le texte ne peut pas etre vide.");
        }
        return valeur.trim();
    }

    /**
     * Vérifie qu'un entier appartient à l'intervalle [min, max].
     *
     * @param valeur entier à valider
     * @param min    borne inférieure incluse
     * @param max    borne supérieure incluse
     * @return la valeur validée
     */
    public static int entierEntre(int valeur, int min, int max) {
        if (valeur < min || valeur > max) {
            throw new IllegalArgumentException("La valeur doit etre comprise entre " + min + " et " + max + ".");
        }
        return valeur;
    }

    private Validateurs() {
        throw new AssertionError("Classe utilitaire : instanciation interdite.");
    }
}
