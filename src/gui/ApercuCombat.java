package gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import combat.ResultatCombat;
import model.ActionCombat;
import model.Competence;

/**
 * État complet envoyé par {@link ControleurCombat} à {@link CombatPanel}.
 *
 * <p>Il contient les deux combattants, le journal, le tour courant, les
 * disponibilités des actions et le résultat éventuel. Toutes les collections
 * sont non modifiables pour préserver le découplage MVC.</p>
 *
 * <p>Les phases, l'action réellement jouée par l'adversaire et la compétence
 * signature réellement utilisée par le joueur sont également transmises : elles
 * permettent à la vue d'animer chaque camp avec les valeurs produites par le
 * moteur, sans jamais recalculer une règle.</p>
 */
public final class ApercuCombat {

    /**
     * Moment de publication de l'aperçu. La phase joueur est publiée dès que
     * son action est appliquée, la phase adversaire juste après : la vue peut
     * ainsi animer la réponse de l'IA sans recalculer la moindre règle.
     */
    public enum PhaseCombat {
        /** Aperçu complet, sans phase d'animation en attente. */
        SYNTHESE,
        /** L'action du joueur vient d'être appliquée par le moteur. */
        JOUEUR,
        /** L'action réelle de l'adversaire vient d'être appliquée par le moteur. */
        ADVERSAIRE
    }

    private final EtatCombattant joueur;
    private final EtatCombattant adversaire;
    private final List<String> journal;
    private final String tour;
    private final String message;
    private final ResultatCombat resultat;
    private final String resultatTexte;
    private final boolean victoire;
    private final boolean actionsActives;
    private final boolean specialProposee;
    private final boolean specialDisponible;
    private final boolean soinPropose;
    private final boolean soinDisponible;
    private final PhaseCombat phase;
    private final ActionCombat actionAdversaire;
    private final Competence competenceAdversaire;
    private final ActionCombat actionJoueur;
    private final Competence competenceJoueur;

    ApercuCombat(EtatCombattant joueur, EtatCombattant adversaire, List<String> journal,
                  String tour, String message, ResultatCombat resultat, String resultatTexte,
                  boolean victoire, boolean actionsActives, boolean specialProposee,
                  boolean specialDisponible, boolean soinPropose, boolean soinDisponible,
                  PhaseCombat phase, ActionCombat actionAdversaire,
                  Competence competenceAdversaire, ActionCombat actionJoueur,
                  Competence competenceJoueur) {
        this.joueur = joueur;
        this.adversaire = adversaire;
        this.journal = Collections.unmodifiableList(new ArrayList<String>(journal));
        this.tour = tour;
        this.message = message;
        this.resultat = resultat;
        this.resultatTexte = resultatTexte;
        this.victoire = victoire;
        this.actionsActives = actionsActives;
        this.specialProposee = specialProposee;
        this.specialDisponible = specialDisponible;
        this.soinPropose = soinPropose;
        this.soinDisponible = soinDisponible;
        this.phase = phase == null ? PhaseCombat.SYNTHESE : phase;
        this.actionAdversaire = actionAdversaire;
        this.competenceAdversaire = competenceAdversaire;
        this.actionJoueur = actionJoueur;
        this.competenceJoueur = competenceJoueur;
    }

    public EtatCombattant getJoueur() {
        return joueur;
    }

    public EtatCombattant getAdversaire() {
        return adversaire;
    }

    public List<String> getJournal() {
        return journal;
    }

    public String getTour() {
        return tour;
    }

    public String getMessage() {
        return message;
    }

    public ResultatCombat getResultat() {
        return resultat;
    }

    public boolean isTerminee() {
        return resultat != null;
    }

    public boolean isVictoire() {
        return victoire;
    }

    public String getResultatTexte() {
        return resultatTexte;
    }

    public boolean isActionsActives() {
        return actionsActives;
    }

    public boolean isSpecialProposee() {
        return specialProposee;
    }

    public boolean isSpecialDisponible() {
        return specialDisponible;
    }

    public boolean isSoinPropose() {
        return soinPropose;
    }

    public boolean isSoinDisponible() {
        return soinDisponible;
    }

    /** @return phase de publication de cet aperçu */
    public PhaseCombat getPhase() {
        return phase;
    }

    /** @return action réellement jouée par l'adversaire, ou {@code null} */
    public ActionCombat getActionAdversaire() {
        return actionAdversaire;
    }

    /** @return compétence réellement utilisée par l'adversaire, ou {@code null} */
    public Competence getCompetenceAdversaire() {
        return competenceAdversaire;
    }

    /** @return action réellement jouée par le joueur, ou {@code null} */
    public ActionCombat getActionJoueur() {
        return actionJoueur;
    }

    /** @return compétence signature réellement utilisée par le joueur, ou {@code null} */
    public Competence getCompetenceJoueur() {
        return competenceJoueur;
    }
}
