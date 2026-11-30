package service;

import interfaces.SelecteurAction;
import interfaces.Soignable;
import model.ActionCombat;
import model.Competence;
import model.Personnage;
import model.TypeCompetence;
import util.Hasard;

/**
 * Stratégie d'IA simple : choisit une action aléatoire parmi les actions
 * réellement possibles pour le personnage courant.
 *
 * <p>Cette classe implémente {@link SelecteurAction}, tout comme
 * {@code SelecteurActionConsole}. Le moteur de combat ne fait donc
 * aucune distinction entre joueur humain et IA.</p>
 */
public class SelecteurActionAleatoire implements SelecteurAction {

    private final Hasard hasard;

    public SelecteurActionAleatoire(Hasard hasard) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        this.hasard = hasard;
    }

    @Override
    public ActionCombat choisirAction(Personnage acteur) {
        if (acteur == null) {
            throw new IllegalArgumentException("L'acteur est obligatoire.");
        }
        if (!acteur.estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas choisir d'action.");
        }

        java.util.List<ActionCombat> actions = new java.util.ArrayList<ActionCombat>();
        actions.add(ActionCombat.ATTAQUER);
        actions.add(ActionCombat.DEFENDRE);
        if (competenceSpecialeDisponible(acteur) != null) {
            actions.add(ActionCombat.COMPETENCE_SPECIALE);
        }
        // Un soin n'est proposé que s'il est réellement possible : sinon le
        // moteur refuserait l'action et le combat s'arrêterait brutalement.
        if (acteur instanceof Soignable && ((Soignable) acteur).peutSoigner(acteur)) {
            actions.add(ActionCombat.SOIGNER);
        }
        return actions.get(hasard.entre(0, actions.size() - 1));
    }

    @Override
    public Competence choisirCompetence(Personnage acteur) {
        if (acteur == null) {
            throw new IllegalArgumentException("L'acteur est obligatoire.");
        }
        Competence speciale = competenceSpecialeDisponible(acteur);
        if (speciale != null) {
            return speciale;
        }
        java.util.List<Competence> utilisables = new java.util.ArrayList<Competence>();
        for (Competence competence : acteur.getCompetences()) {
            if (competence.getTypeCompetence() == TypeCompetence.ATTAQUE
                    && acteur.peutUtiliserCompetence(competence)) {
                utilisables.add(competence);
            }
        }
        if (utilisables.isEmpty()) {
            return null;
        }
        return utilisables.get(hasard.entre(0, utilisables.size() - 1));
    }

    /** @return la compétence signature si elle est réellement utilisable */
    private Competence competenceSpecialeDisponible(Personnage acteur) {
        Competence speciale = acteur.getCompetenceSpeciale();
        if (speciale == null || !acteur.peutUtiliserCompetence(speciale)) {
            return null;
        }
        return speciale;
    }
}
