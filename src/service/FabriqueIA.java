package service;

import model.DifficulteIA;
import model.Personnage;
import util.Hasard;

/**
 * Fabrique des stratégies et des sélecteurs d'IA.
 *
 * <p>C'est le seul point où la difficulté choisie par le joueur est traduite
 * en polymorphisme concret. La console et la GUI ne manipulent ensuite que
 * le contrat {@code SelecteurAction}, exactement comme pour un joueur humain.</p>
 */
public final class FabriqueIA {

    private FabriqueIA() {
        throw new AssertionError("Classe utilitaire : instanciation interdite.");
    }

    /**
     * Crée la stratégie correspondant à la difficulté demandée.
     *
     * @param difficulte niveau de difficulté, non {@code null}
     * @param hasard     générateur injecté pour les décisions éventuellement aléatoires
     * @return stratégie polymorphique
     */
    public static StrategieDecision creerStrategie(DifficulteIA difficulte, Hasard hasard) {
        if (difficulte == null) {
            throw new IllegalArgumentException("La difficulte est obligatoire.");
        }
        switch (difficulte) {
            case FACILE:
                return new StrategieFacile(hasard);
            case NORMAL:
                return new StrategieNormal(hasard);
            case DIFFICILE:
                return new StrategieDifficile(hasard);
            default:
                throw new IllegalStateException("Difficulte non prise en charge : " + difficulte);
        }
    }

    /**
     * Crée un sélecteur stratégique complet, déjà informé de son adversaire.
     *
     * @param hasard     générateur injecté
     * @param difficulte difficulté choisie
     * @param cible      adversaire analysé par l'IA (joueur humain)
     * @return sélecteur prêt à être injecté dans {@code Combat}
     */
    public static SelecteurActionStrategique creerSelecteur(
            Hasard hasard, DifficulteIA difficulte, Personnage cible) {
        StrategieDecision strategie = creerStrategie(difficulte, hasard);
        return new SelecteurActionStrategique(hasard, strategie, cible);
    }
}
