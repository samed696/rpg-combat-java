package service;

import interfaces.SelecteurAction;
import interfaces.Soignable;

import model.ActionCombat;
import model.Competence;
import model.DifficulteIA;
import model.Personnage;
import util.Hasard;

/**
 * Sélecteur d'action de l'IA stratégique.
 *
 * <p>Il implémente exactement {@link SelecteurAction} : le moteur de combat ne
 * sait donc pas si le combattant est humain, aléatoire ou stratégique. La seule
 * information supplémentaire est l'adversaire, fournie à la construction par
 * la console ou par le contrôleur graphique, afin d'alimenter le
 * {@link ContexteDecision}.</p>
 *
 * <p>Avant de renvoyer une action, le sélecteur vérifie qu'elle est réellement
 * possible avec les PV, le mana, l'endurance, la foi, les usages et le cooldown
 * courants. Une proposition invalide est remplacée par une attaque normale :
 * l'IA ne peut donc jamais bloquer le combat sur une action impossible.</p>
 */
public final class SelecteurActionStrategique implements SelecteurAction {

    private final Hasard hasard;
    private final StrategieDecision strategie;
    private final DifficulteIA difficulte;

    private Personnage adversaire;
    private int pvActeurPrecedent = -1;
    private int pvAdversairePrecedent = -1;
    private int tour = 0;

    /** Décision mise en cache pour que {@code choisirCompetence} reste cohérent. */
    private Personnage dernierActeur;
    private ActionCombat derniereAction;
    private Competence derniereCompetence;

    /**
     * Construit un sélecteur à partir d'une stratégie déjà choisie.
     *
     * @param hasard     générateur injecté, conservé pour les contrôles et les tests
     * @param strategie  stratégie polymorphique à utiliser
     * @param adversaire adversaire observé, ou {@code null} si inconnu
     */
    public SelecteurActionStrategique(Hasard hasard, StrategieDecision strategie,
                                      Personnage adversaire) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        if (strategie == null) {
            throw new IllegalArgumentException("La strategie est obligatoire.");
        }
        this.hasard = hasard;
        this.strategie = strategie;
        this.difficulte = strategie.getDifficulte();
        this.adversaire = adversaire;
        memoriserEtatInitial();
    }

    /**
     * Construit un sélecteur directement depuis un niveau de difficulté.
     *
     * @param hasard     générateur injecté
     * @param difficulte difficulté de l'IA
     * @param adversaire adversaire observé, ou {@code null}
     */
    public SelecteurActionStrategique(Hasard hasard, DifficulteIA difficulte,
                                      Personnage adversaire) {
        this(hasard, FabriqueIA.creerStrategie(difficulte, hasard), adversaire);
    }

    /** @return difficulté effective de ce sélecteur */
    public DifficulteIA getDifficulte() {
        return difficulte;
    }

    /** @return stratégie polymorphique utilisée, utile pour les tests */
    public StrategieDecision getStrategie() {
        return strategie;
    }

    /** @return adversaire analysé par l'IA, ou {@code null} */
    public Personnage getAdversaire() {
        return adversaire;
    }

    /** @return générateur injecté dans ce sélecteur */
    public Hasard getHasard() {
        return hasard;
    }

    /** @return numéro de la prochaine décision prise par ce sélecteur */
    public int getTour() {
        return tour;
    }

    /**
     * Remplace l'adversaire observé et réinitialise la mémoire des tours.
     * Utile quand une même fabrique sert à plusieurs combats consécutifs.
     *
     * @param adversaire nouvel adversaire, ou {@code null}
     */
    public void definirAdversaire(Personnage adversaire) {
        this.adversaire = adversaire;
        memoriserEtatInitial();
        effacerDecision();
    }

    @Override
    public ActionCombat choisirAction(Personnage acteur) {
        verifierActeur(acteur);
        ContexteDecision contexte = creerContexte(acteur);

        ActionCombat choix = strategie.choisirAction(contexte);
        if (choix == null || !estActionPossible(acteur, choix)) {
            choix = ActionCombat.ATTAQUER;
        }

        dernierActeur = acteur;
        derniereAction = choix;
        derniereCompetence = null;
        if (choix == ActionCombat.COMPETENCE_SPECIALE) {
            derniereCompetence = competenceUtilisable(strategie.choisirCompetence(contexte), acteur);
        }
        return choix;
    }

    @Override
    public Competence choisirCompetence(Personnage acteur) {
        verifierActeur(acteur);

        if (acteur == dernierActeur
                && derniereAction == ActionCombat.COMPETENCE_SPECIALE
                && derniereCompetence != null) {
            return derniereCompetence;
        }

        ContexteDecision contexte = creerContexte(acteur);
        Competence choix = strategie.choisirCompetence(contexte);
        return competenceUtilisable(choix, acteur);
    }

    private Competence competenceUtilisable(Competence proposee, Personnage acteur) {
        if (proposee != null && acteur.peutUtiliserCompetence(proposee)) {
            return proposee;
        }
        Competence signature = acteur.getCompetenceSpeciale();
        if (signature != null && acteur.peutUtiliserCompetence(signature)) {
            return signature;
        }
        return null;
    }

    private boolean estActionPossible(Personnage acteur, ActionCombat action) {
        switch (action) {
            case ATTAQUER:
            case DEFENDRE:
                return true;
            case COMPETENCE_SPECIALE:
                Competence speciale = acteur.getCompetenceSpeciale();
                return speciale != null && acteur.peutUtiliserCompetence(speciale);
            case SOIGNER:
                return acteur instanceof Soignable && ((Soignable) acteur).peutSoigner(acteur);
            default:
                return false;
        }
    }

    private ContexteDecision creerContexte(Personnage acteur) {
        ContexteDecision contexte = new ContexteDecision(
                acteur, adversaire, pvActeurPrecedent, pvAdversairePrecedent, tour);
        pvActeurPrecedent = acteur.getPointsVie();
        if (adversaire != null) {
            pvAdversairePrecedent = adversaire.getPointsVie();
        }
        tour++;
        return contexte;
    }

    private void memoriserEtatInitial() {
        pvActeurPrecedent = -1;
        pvAdversairePrecedent = adversaire == null ? -1 : adversaire.getPointsVie();
        tour = 0;
    }

    private void effacerDecision() {
        dernierActeur = null;
        derniereAction = null;
        derniereCompetence = null;
    }

    private static void verifierActeur(Personnage acteur) {
        if (acteur == null) {
            throw new IllegalArgumentException("L'acteur est obligatoire.");
        }
        if (!acteur.estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas choisir d'action.");
        }
    }
}
