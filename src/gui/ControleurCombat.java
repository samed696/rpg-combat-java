package gui;

import java.util.ArrayList;
import java.util.List;

import combat.Combat;
import combat.ResultatCombat;
import interfaces.Magique;
import interfaces.SelecteurAction;
import interfaces.Soignable;
import model.ActionCombat;
import model.Competence;
import model.DifficulteIA;
import model.Paladin;
import model.Personnage;
import service.FabriqueIA;
import service.FabriquePersonnage;
import service.SelecteurActionAleatoire;
import util.Hasard;

/**
 * Contrôleur (MVC) de l'écran de combat.
 *
 * <p>Il récupère le personnage depuis {@link GameState}, crée l'adversaire via
 * {@link FabriquePersonnage}, puis pilote {@link Combat} tour par tour. Aucune
 * règle de dégâts, de ressources ou de victoire n'est réécrite ici : le
 * contrôleur valide la disponibilité des actions et laisse le moteur appliquer
 * les règles métier.</p>
 *
 * <p>À la fin du combat, le résultat est confié une seule fois à
 * l'{@link service.HistoriqueCombat} partagé par le {@link GameState}, exactement
 * comme le fait la version console.</p>
 */
public final class ControleurCombat {

    /** Récepteur des mises à jour de l'écran de combat. */
    public interface Observateur {
        void combatModifie(ApercuCombat apercu);
    }

    private final GameState gameState;
    private final Personnage joueur;
    private final Personnage adversaire;
    private final Combat combat;
    private final SelecteurAction selecteurAdversaire;
    private final DifficulteIA difficulteIA;
    private Observateur observateur;
    private final List<String> journalAffiche;
    /** Numéro du tour complet joueur + adversaire affiché dans le journal. */
    private int numeroTour;
    private String message;
    private boolean victoire;
    /** Garantit qu'un résultat n'est ajouté qu'une seule fois à l'historique. */
    private boolean resultatEnregistre;
    private ApercuCombat apercu;

    /**
     * Prépare un combat contre un adversaire créé par la fabrique existante.
     *
     * @param gameState état partagé contenant le personnage du joueur
     * @param hasard    générateur injecté, également utilisé par l'IA
     * @param observateur vue à prévenir, ou {@code null}
     */
    public ControleurCombat(GameState gameState, Hasard hasard, Observateur observateur) {
        this(gameState, hasard, gameState == null ? DifficulteIA.NORMAL
                : gameState.getDifficulteIA(), observateur);
    }

    /**
     * Prépare un combat en utilisant explicitement la difficulté choisie.
     *
     * @param gameState   état partagé contenant le personnage du joueur
     * @param hasard      générateur injecté, également utilisé par l'IA
     * @param difficulte  difficulté stratégique de l'adversaire
     * @param observateur vue à prévenir, ou {@code null}
     */
    public ControleurCombat(GameState gameState, Hasard hasard, DifficulteIA difficulte,
                            Observateur observateur) {
        if (gameState == null || !gameState.aPersonnage()) {
            throw new IllegalArgumentException("Un personnage doit avoir ete cree avant le combat.");
        }
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        if (difficulte == null) {
            throw new IllegalArgumentException("La difficulte est obligatoire.");
        }
        this.gameState = gameState;
        this.joueur = gameState.getPersonnage();
        this.adversaire = FabriquePersonnage.creerAdversaireAleatoire(hasard);
        this.difficulteIA = difficulte;
        this.selecteurAdversaire = FabriqueIA.creerSelecteur(hasard, difficulte, joueur);
        this.combat = new Combat(joueur, adversaire,
                new SelecteurActionAleatoire(hasard), selecteurAdversaire, hasard);
        this.observateur = observateur;
        this.journalAffiche = new ArrayList<String>();
        this.message = "A vous de jouer.";
        demarrer();
    }

    /**
     * Surcharge de test : adversaire et stratégie d'IA injectés.
     *
     * <p>Elle permet de rendre les tours de l'adversaire déterministes dans les
     * tests Swing, tout en utilisant exactement le même moteur et les mêmes
     * règles. L'application n'emploie que le constructeur principal, qui crée
     * l'adversaire via {@link FabriquePersonnage}.</p>
     *
     * @param gameState           état partagé contenant le joueur
     * @param adversaire          adversaire déjà construit
     * @param selecteurAdversaire stratégie déterministe de l'adversaire
     * @param hasard              générateur injecté
     * @param observateur         vue à prévenir, ou {@code null}
     */
    public ControleurCombat(GameState gameState, Personnage adversaire,
                            SelecteurAction selecteurAdversaire, Hasard hasard,
                            Observateur observateur) {
        this(gameState, adversaire, selecteurAdversaire,
                gameState == null ? DifficulteIA.NORMAL : gameState.getDifficulteIA(),
                hasard, observateur);
    }

    /**
     * Surcharge de test complète : adversaire, stratégie et difficulté injectés.
     *
     * @param gameState           état partagé contenant le joueur
     * @param adversaire          adversaire déjà construit
     * @param selecteurAdversaire stratégie déterministe de l'adversaire
     * @param difficulte          difficulté annoncée pour ce combat
     * @param hasard              générateur injecté
     * @param observateur         vue à prévenir, ou {@code null}
     */
    public ControleurCombat(GameState gameState, Personnage adversaire,
                            SelecteurAction selecteurAdversaire, DifficulteIA difficulte,
                            Hasard hasard, Observateur observateur) {
        if (gameState == null || !gameState.aPersonnage()) {
            throw new IllegalArgumentException("Un personnage doit avoir ete cree avant le combat.");
        }
        if (adversaire == null || selecteurAdversaire == null || hasard == null || difficulte == null) {
            throw new IllegalArgumentException("Adversaire, selecteur, difficulte et hasard sont obligatoires.");
        }
        this.gameState = gameState;
        this.joueur = gameState.getPersonnage();
        this.adversaire = adversaire;
        this.selecteurAdversaire = selecteurAdversaire;
        this.difficulteIA = difficulte;
        this.combat = new Combat(joueur, adversaire,
                new SelecteurActionAleatoire(hasard), selecteurAdversaire, hasard);
        this.observateur = observateur;
        this.journalAffiche = new ArrayList<String>();
        this.message = "A vous de jouer.";
        demarrer();
    }

    /**
     * Initialise le combat et notifie la vue.
     *
     * <p>Un nouveau combat démarre avec un drapeau d'enregistrement remis à
     * zéro : son résultat sera ajouté une seule fois, en plus des précédents.</p>
     */
    public void demarrer() {
        combat.initialiser();
        journalAffiche.clear();
        numeroTour = 1;
        journalAffiche.add("Un adversaire apparait : " + adversaire.getClasse()
                + " " + adversaire.getNom() + ".");
        journalAffiche.add("Tour 1 - a vous de jouer.");
        message = "A vous de jouer.";
        victoire = false;
        resultatEnregistre = false;
        notifier();
    }

    /**
     * Inscrit la vue qui doit recevoir les mises à jour.
     *
     * <p>La vue s'enregistre elle-même dans son constructeur : ainsi le
     * câblage MVC est garanti, même quand le contrôleur a été créé sans
     * observateur. Un aperçu déjà disponible est immédiatement repoussé.</p>
     *
     * @param observateur vue à prévenir, ou {@code null} pour la retirer
     */
    public void setObservateur(Observateur observateur) {
        this.observateur = observateur;
        if (observateur != null && apercu != null) {
            observateur.combatModifie(apercu);
        }
    }

    /** @return aperçu courant, non modifiable */
    public ApercuCombat getApercu() {
        return apercu;
    }

    /** @return personnage du joueur issu de {@link GameState} */
    public Personnage getJoueur() {
        return joueur;
    }

    /** @return adversaire créé par la fabrique */
    public Personnage getAdversaire() {
        return adversaire;
    }

    /** @return moteur de combat utilisé, utile pour les tests d'interface */
    public Combat getCombat() {
        return combat;
    }

    /** @return difficulté stratégique configurée pour l'adversaire */
    public DifficulteIA getDifficulteIA() {
        return difficulteIA;
    }

    /** @return stratégie réellement injectée dans le combat */
    public SelecteurAction getSelecteurAdversaire() {
        return selecteurAdversaire;
    }

    /** @return {@code true} si le joueur doit agir */
    public boolean estTourJoueur() {
        return !combat.estTermine() && combat.estTourPremier();
    }

    /**
     * Vérifie qu'une action peut être jouée sans l'appliquer.
     *
     * <p>La vue utilise cette méthode avant de lancer une animation : le calcul
     * métier reste ainsi unique et n'est déclenché qu'à l'impact visuel.</p>
     *
     * @param action action envisagée par le joueur
     * @return {@code true} si l'action est légale et disponible
     */
    public boolean peutJouer(ActionCombat action) {
        return estTourJoueur() && estActionValide(action);
    }

    /**
     * @return compétence réellement concernée par l'action du joueur, ou
     *         {@code null} pour une action sans compétence affichée
     */
    public Competence getCompetencePourAction(ActionCombat action) {
        if (action == ActionCombat.COMPETENCE_SPECIALE) {
            return competencePour(joueur);
        }
        if (action == ActionCombat.SOIGNER && joueur instanceof Soignable) {
            for (Competence competence : joueur.getCompetences()) {
                if (competence.estSoin()) {
                    return competence;
                }
            }
        }
        return null;
    }

    /**
     * Applique une action du joueur puis, si le combat continue, le tour de l'IA.
     *
     * @param action action choisie dans l'interface
     */
    public void jouer(ActionCombat action) {
        if (combat.estTermine()) {
            message = "Le combat est termine.";
            notifier();
            return;
        }
        if (!combat.estTourPremier()) {
            message = "Attendez le tour de l'adversaire.";
            notifier();
            return;
        }
        if (!estActionValide(action)) {
            notifier();
            return;
        }
        // Seule la compétence signature est publiée : le moteur l'utilise
        // effectivement pour COMPETENCE_SPECIALE, quelle que soit la valeur
        // proposée par le sélecteur. Les autres actions n'ont pas de sort à
        // afficher, même quand le personnage sait se soigner.
        Competence competenceJoueur = action == ActionCombat.COMPETENCE_SPECIALE
                ? competencePour(joueur) : null;

        // Un tour complet = une action du joueur + la réponse de l'adversaire.
        // Le compteur interne du moteur avance deux fois par tour complet : il
        // ne doit donc pas servir de numéro d'affichage dans le journal.
        int tour = numeroTour;
        try {
            List<String> lignes = combat.jouerTour(action, competencePour(joueur));
            ajouterLignes(tour, joueur.getNom(), lignes);

            if (combat.estTermine()) {
                // Victoire directe : aucune réponse de l'IA n'est jouée, donc
                // aucune animation ennemie ne doit être demandée à la vue.
                terminerSiNecessaire();
                numeroTour++;
                notifier(ApercuCombat.PhaseCombat.JOUEUR, null, null,
                        action, competenceJoueur);
                return;
            }

            // Le résultat du joueur est publié avant la réponse : la vue peut
            // mémoriser l'action adverse réelle et l'animer à son impact.
            notifier(ApercuCombat.PhaseCombat.JOUEUR, null, null,
                    action, competenceJoueur);

            ActionCombat actionIA = selecteurAdversaire.choisirAction(adversaire);
            Competence competenceIA = null;
            if (actionIA == ActionCombat.COMPETENCE_SPECIALE) {
                competenceIA = selecteurAdversaire.choisirCompetence(adversaire);
            }
            List<String> lignesIA = combat.jouerTour(actionIA, competenceIA);
            ajouterLignes(tour, adversaire.getNom(), lignesIA);
            terminerSiNecessaire();
            numeroTour++;
            notifier(ApercuCombat.PhaseCombat.ADVERSAIRE, actionIA, competenceIA,
                    action, competenceJoueur);
            return;
        } catch (IllegalStateException e) {
            message = "Action refusée : " + e.getMessage();
        }
        notifier();
    }

    private void ajouterLignes(int tour, String combattant, List<String> lignes) {
        journalAffiche.add("Tour " + tour + " - " + combattant);
        journalAffiche.addAll(lignes);
    }

    /**
     * Conclut le combat et enregistre son résultat dans l'historique partagé.
     *
     * <p>Le chemin d'enregistrement est exactement celui de la console :
     * {@code historique.ajouter(joueur, resultat)}, qui met à jour le palmarès
     * puis conserve le résultat. Le drapeau {@link #resultatEnregistre} garantit
     * qu'un rafraîchissement de la vue ou un appel supplémentaire à
     * {@link #jouer(ActionCombat)} ne crée pas de doublon.</p>
     */
    private void terminerSiNecessaire() {
        if (!combat.estTermine()) {
            message = "A vous de jouer.";
            return;
        }
        ResultatCombat resultat = combat.getResultat();
        victoire = resultat.getVainqueur() == joueur;
        String issue = victoire ? "Victoire" : "Défaite";
        message = issue + " !";
        journalAffiche.add("Résultat : " + issue + ". " + resultat.getVainqueur().getNom()
                + " l'emporte en " + resultat.getNombreTours() + " tours.");
        if (!resultatEnregistre) {
            gameState.getHistorique().ajouter(gameState.getJoueur(), resultat);
            resultatEnregistre = true;
        }
    }

    /** Vérifie une action sur le personnage du joueur. */
    private boolean estActionValide(ActionCombat action) {
        if (action == null) {
            message = "Action inconnue.";
            return false;
        }
        switch (action) {
            case ATTAQUER:
            case DEFENDRE:
                return true;

            case COMPETENCE_SPECIALE:
                Competence speciale = joueur.getCompetenceSpeciale();
                if (speciale == null || !joueur.peutUtiliserCompetence(speciale)) {
                    message = "Competence speciale indisponible : ressources insuffisantes.";
                    return false;
                }
                return true;

            case SOIGNER:
                if (!(joueur instanceof Soignable)) {
                    message = "Votre classe ne sait pas se soigner.";
                    return false;
                }
                if (!((Soignable) joueur).peutSoigner(joueur)) {
                    message = "Soin impossible : PV pleins ou ressources insuffisantes.";
                    return false;
                }
                return true;

            default:
                message = "Action non prise en charge.";
                return false;
        }
    }

    private static Competence competencePour(Personnage acteur) {
        Competence speciale = acteur.getCompetenceSpeciale();
        return (speciale == null) ? null : speciale;
    }

    private void notifier() {
        notifier(ApercuCombat.PhaseCombat.SYNTHESE, null, null, null, null);
    }

    /**
     * Publie un aperçu daté d'une phase de combat. La vue reçoit d'abord le
     * résultat de l'action du joueur, puis l'action réelle de l'IA : elle peut
     * ainsi différer l'affichage de la réponse adverse jusqu'à son impact.
     */
    private void notifier(ApercuCombat.PhaseCombat phase, ActionCombat actionAdversaire,
                          Competence competenceAdversaire, ActionCombat actionJoueur,
                          Competence competenceJoueur) {
        apercu = construireApercu(phase, actionAdversaire, competenceAdversaire,
                actionJoueur, competenceJoueur);
        if (observateur != null) {
            observateur.combatModifie(apercu);
        }
    }

    private ApercuCombat construireApercu(ApercuCombat.PhaseCombat phase,
                                          ActionCombat actionAdversaire,
                                          Competence competenceAdversaire,
                                          ActionCombat actionJoueur,
                                          Competence competenceJoueur) {
        Competence speciale = joueur.getCompetenceSpeciale();
        boolean specialProposee = speciale != null;
        boolean specialDisponible = specialProposee && joueur.peutUtiliserCompetence(speciale);
        boolean soinPropose = joueur instanceof Soignable;
        boolean soinDisponible = soinPropose && ((Soignable) joueur).peutSoigner(joueur);
        ResultatCombat resultat = combat.getResultat();

        String tour;
        if (resultat != null) {
            tour = "Combat termine";
        } else if (combat.estTourPremier()) {
            tour = "Votre tour";
        } else {
            tour = "Tour de l'adversaire";
        }

        return new ApercuCombat(
                creerEtat(joueur),
                creerEtat(adversaire),
                journalAffiche,
                tour,
                message,
                resultat,
                (resultat == null) ? "" : resultat.getResume(),
                victoire,
                estTourJoueur(),
                specialProposee,
                specialDisponible,
                soinPropose,
                soinDisponible,
                phase,
                actionAdversaire,
                competenceAdversaire,
                actionJoueur,
                competenceJoueur);
    }

    private static EtatCombattant creerEtat(Personnage personnage) {
        String nomRessource;
        int ressourceActuelle;
        int ressourceMax;
        if (personnage instanceof Magique) {
            Magique magique = (Magique) personnage;
            nomRessource = "Mana";
            ressourceActuelle = magique.getMana();
            ressourceMax = magique.getManaMax();
        } else if (personnage instanceof Paladin) {
            Paladin paladin = (Paladin) personnage;
            nomRessource = "Foi";
            ressourceActuelle = paladin.getFoi();
            ressourceMax = paladin.getFoiMax();
        } else {
            nomRessource = "Endurance";
            ressourceActuelle = personnage.getEndurance();
            ressourceMax = personnage.getEnduranceMax();
        }

        Competence speciale = personnage.getCompetenceSpeciale();
        String competenceTexte = (speciale == null) ? "Aucune"
                : speciale.getNom()
                        + " | Mana " + speciale.getCoutMana()
                        + " | Cooldown " + speciale.getCooldownRestant()
                        + "/" + speciale.getCooldownTours()
                        + " | " + speciale.getUtilisationsRestantes()
                        + "/" + speciale.getUtilisationsMax();

        return new EtatCombattant(
                personnage.getNom(),
                personnage.getClasse(),
                personnage.getPointsVie() + " / " + personnage.getPointsVieMax(),
                pourcentage(personnage.getPointsVie(), personnage.getPointsVieMax()),
                nomRessource,
                nomRessource + " " + ressourceActuelle + " / " + ressourceMax,
                pourcentage(ressourceActuelle, ressourceMax),
                competenceTexte,
                personnage.getNiveau(),
                "Arme : " + personnage.getArme());
    }

    private static int pourcentage(int valeur, int maximum) {
        if (maximum <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, valeur * 100 / maximum));
    }
}
