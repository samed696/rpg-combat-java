package main;

import interfaces.SelecteurAction;
import interfaces.Soignable;

import java.util.ArrayList;
import java.util.List;

import model.ActionCombat;
import model.Competence;
import model.Personnage;
import model.TypeCompetence;
import util.Clavier;

/**
 * Stratégie de choix d'action pour un joueur humain en mode console.
 *
 * <p>Elle implémente exactement le même contrat que {@code SelecteurActionAleatoire}.
 * Le moteur {@code Combat} n'a donc aucune connaissance de la console : il
 * reçoit simplement une action et une compétence.</p>
 */
public class SelecteurActionConsole implements SelecteurAction {

    private final Clavier clavier;

    public SelecteurActionConsole(Clavier clavier) {
        if (clavier == null) {
            throw new IllegalArgumentException("Le clavier est obligatoire.");
        }
        this.clavier = clavier;
    }

    @Override
    public ActionCombat choisirAction(Personnage acteur) {
        if (acteur == null) {
            throw new IllegalArgumentException("L'acteur est obligatoire.");
        }
        System.out.println();
        System.out.println("--- Tour de " + acteur.getNom() + " (" + acteur.getClasse() + ") ---");

        List<ActionCombat> actions = new ArrayList<ActionCombat>();
        actions.add(ActionCombat.ATTAQUER);
        actions.add(ActionCombat.DEFENDRE);
        Competence speciale = competenceSpecialeDisponible(acteur);
        if (speciale != null) {
            actions.add(ActionCombat.COMPETENCE_SPECIALE);
        }
        if (acteur instanceof Soignable && ((Soignable) acteur).peutSoigner(acteur)) {
            actions.add(ActionCombat.SOIGNER);
        }

        for (int i = 0; i < actions.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + libelleAction(actions.get(i)));
        }
        if (acteur.getCompetenceSpeciale() != null) {
            System.out.println("  Competence : " + acteur.getCompetenceSpeciale());
        }
        int choix = clavier.lireEntier("Votre action : ", 1, actions.size());
        return actions.get(choix - 1);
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
        List<Competence> utilisables = new ArrayList<Competence>();
        for (Competence competence : acteur.getCompetences()) {
            if (competence.getTypeCompetence() == TypeCompetence.ATTAQUE
                    && acteur.peutUtiliserCompetence(competence)) {
                utilisables.add(competence);
            }
        }
        if (utilisables.isEmpty()) {
            throw new IllegalStateException("Aucune competence utilisable pour " + acteur.getNom() + ".");
        }

        System.out.println("Competences disponibles :");
        for (int i = 0; i < utilisables.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + utilisables.get(i));
        }
        int choix = clavier.lireEntier("Choisissez une competence : ", 1, utilisables.size());
        return utilisables.get(choix - 1);
    }

    /** @return la compétence signature si elle est réellement utilisable */
    private Competence competenceSpecialeDisponible(Personnage acteur) {
        Competence speciale = acteur.getCompetenceSpeciale();
        if (speciale == null || !acteur.peutUtiliserCompetence(speciale)) {
            return null;
        }
        return speciale;
    }

    private String libelleAction(ActionCombat action) {
        switch (action) {
            case ATTAQUER:
                return "Attaque normale";
            case DEFENDRE:
                return "Se defendre";
            case COMPETENCE_SPECIALE:
                return "Utiliser une competence speciale";
            case SOIGNER:
                return "Se soigner";
            default:
                return action.name();
        }
    }
}
