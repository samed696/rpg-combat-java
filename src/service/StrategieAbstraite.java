package service;

import model.Competence;
import model.DifficulteIA;
import model.TypeCompetence;
import model.TypeRessource;
import util.Hasard;

/**
 * Base commune des trois stratégies : randomisation injectée, accès à la
 * difficulté et choix sûr d'une compétence d'attaque utilisable.
 */
abstract class StrategieAbstraite implements StrategieDecision {

    protected final Hasard hasard;
    private final DifficulteIA difficulte;

    StrategieAbstraite(Hasard hasard, DifficulteIA difficulte) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        if (difficulte == null) {
            throw new IllegalArgumentException("La difficulte est obligatoire.");
        }
        this.hasard = hasard;
        this.difficulte = difficulte;
    }

    @Override
    public final DifficulteIA getDifficulte() {
        return difficulte;
    }

    /**
     * Retourne préférentiellement la signature de la classe (même quand il
     * s'agit d'un soin, comme le Soin sacré du Paladin), puis une attaque
     * utilisable. Les compétences de soin classiques sont exclues : elles
     * dépendent de l'action SOIGNER, pas de COMPETENCE_SPECIALE.
     */
    @Override
    public Competence choisirCompetence(ContexteDecision contexte) {
        if (contexte == null) {
            throw new IllegalArgumentException("Le contexte est obligatoire.");
        }
        Competence speciale = contexte.getCompetenceSpeciale();
        if (speciale != null && contexte.peutUtiliserSpecial()) {
            return speciale;
        }
        for (Competence competence : contexte.getActeur().getCompetences()) {
            if (competence.getTypeCompetence() == TypeCompetence.ATTAQUE
                    && contexte.getActeur().peutUtiliserCompetence(competence)) {
                return competence;
            }
        }
        return null;
    }

    /** Vérifie que la ressource historique (endurance, foi ou mana) est suffisante. */
    protected final boolean ressourceSecondaireSuffisante(ContexteDecision contexte) {
        Competence speciale = contexte.getCompetenceSpeciale();
        if (speciale == null) {
            return false;
        }
        TypeRessource ressource = speciale.getTypeRessource();
        if (ressource == TypeRessource.ENDURANCE) {
            return contexte.getEndurance() >= speciale.getCout();
        }
        if (ressource == TypeRessource.FOI) {
            return contexte.getFoi() >= speciale.getCout();
        }
        if (ressource == TypeRessource.MANA) {
            return contexte.getMana() >= speciale.getCout();
        }
        return true;
    }
}
