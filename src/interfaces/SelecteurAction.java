package interfaces;

import model.ActionCombat;
import model.Competence;
import model.Personnage;

/**
 * Contrat utilisé par le moteur de combat pour obtenir la décision d'un combattant.
 *
 * <p>Cette interface découple complètement {@code Combat} de la console :
 * {@code SelecteurActionConsole} demande au joueur humain,
 * {@code SelecteurActionAleatoire} simule l'IA. Le moteur de combat manipule
 * uniquement ce contrat, jamais l'une des deux implémentations.</p>
 */
public interface SelecteurAction {

    /**
     * Demande l'action à réaliser pour le tour courant.
     *
     * @param acteur personnage qui joue
     * @return action choisie
     */
    ActionCombat choisirAction(Personnage acteur);

    /**
     * Demande la compétence à utiliser si l'action est COMPETENCE_SPECIALE.
     *
     * @param acteur personnage qui joue
     * @return compétence choisie, ou {@code null} si l'action n'en nécessite pas
     */
    Competence choisirCompetence(Personnage acteur);
}
