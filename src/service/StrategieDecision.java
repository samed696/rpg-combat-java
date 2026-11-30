package service;

import model.ActionCombat;
import model.Competence;
import model.DifficulteIA;

/**
 * Contrat polymorphique des stratégies de l'IA.
 *
 * <p>Une stratégie ne connaît ni la console ni le moteur de combat : elle reçoit
 * un {@link ContexteDecision} immuable et propose une action. Le
 * {@link SelecteurActionStrategique} vérifie ensuite que cette proposition est
 * réellement jouable avant de la transmettre au moteur.</p>
 */
public interface StrategieDecision {

    /** @return difficulté représentée par cette stratégie */
    DifficulteIA getDifficulte();

    /**
     * Choisit l'action du tour courant.
     *
     * @param contexte état observable du combat
     * @return action proposée, jamais {@code null}
     */
    ActionCombat choisirAction(ContexteDecision contexte);

    /**
     * Choisit la compétence à associer à {@link ActionCombat#COMPETENCE_SPECIALE}.
     *
     * @param contexte état observable du combat
     * @return compétence proposée, ou {@code null} si aucune n'est utilisable
     */
    Competence choisirCompetence(ContexteDecision contexte);
}
