package service;

import model.ActionCombat;
import model.DifficulteIA;
import util.Hasard;

/**
 * Difficulté Facile : décisions volontairement simples et parfois sous-optimales.
 *
 * <p>L'IA attaque le plus souvent, se défend au hasard et n'envisage sa
 * compétence signature que rarement. Elle refuse aussi d'utiliser la dernière
 * utilisation disponible : les compétences restent donc limitées, comme
 * demandé pour ce niveau.</p>
 */
final class StrategieFacile extends StrategieAbstraite {

    private static final double PROBABILITE_SPECIALE = 0.35;
    private static final double PROBABILITE_SOIN = 0.50;
    private static final double PROBABILITE_DEFENSE = 0.15;

    StrategieFacile(Hasard hasard) {
        super(hasard, DifficulteIA.FACILE);
    }

    @Override
    public ActionCombat choisirAction(ContexteDecision contexte) {
        if (contexte == null) {
            throw new IllegalArgumentException("Le contexte est obligatoire.");
        }

        boolean etatFavorable = contexte.getPourcentagePVActeur() > 50
                && contexte.getPourcentageMana() >= 40
                && contexte.getUtilisationsRestantesSpecial() > 1
                && contexte.peutUtiliserSpecial()
                && ressourceSecondaireSuffisante(contexte);
        if (etatFavorable && hasard.probabilite(PROBABILITE_SPECIALE)) {
            return ActionCombat.COMPETENCE_SPECIALE;
        }

        // Un soin n'est tenté que rarement : l'IA facile ne optimise pas sa survie.
        if (contexte.isSoinDisponible() && contexte.getPourcentagePVActeur() < 30
                && hasard.probabilite(PROBABILITE_SOIN)) {
            return ActionCombat.SOIGNER;
        }

        if (hasard.probabilite(PROBABILITE_DEFENSE)) {
            return ActionCombat.DEFENDRE;
        }
        return ActionCombat.ATTAQUER;
    }
}
