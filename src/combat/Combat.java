package combat;

import interfaces.SelecteurAction;
import interfaces.Soignable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import model.ActionCombat;
import model.Competence;
import model.Joueur;
import model.Personnage;
import service.SelecteurActionAleatoire;
import util.ConstantesJeu;
import util.Hasard;

/**
 * Moteur de combat tour par tour.
 *
 * <p><strong>Responsabilité unique :</strong> appliquer les règles du combat et
 * produire un {@link ResultatCombat}. Cette classe ne contient aucun
 * {@code System.out.println} : elle retourne un résultat et un journal que la
 * console affichera plus tard.</p>
 *
 * <p>Le moteur ne connaît que l'abstraction {@link Personnage} et le contrat
 * {@link SelecteurAction}. Il fonctionne donc indifféremment avec un joueur
 * humain ou avec l'IA.</p>
 *
 * <p>Les deux combattants sont conservés dans une {@link List} de
 * {@link Personnage} : l'index courant désigne l'attaquant, l'autre la cible.
 * Cette liste est la seule source de vérité pour les tours et le résultat.</p>
 */
public class Combat {

    private final List<Personnage> combattants;
    private final List<SelecteurAction> selecteurs;
    private final Hasard hasard;
    private int nombreTours;
    private final List<String> journal;
    private boolean initialise;
    /** Index du combattant courant dans {@link #combattants} (0 = premier, 1 = second). */
    private int combattantCourant;
    private ResultatCombat resultat;

    /**
     * Combat opposant un joueur humain à une IA.
     *
     * @param joueur          joueur humain et son personnage
     * @param adversaire      personnage contrôlé par l'IA
     * @param selecteurJoueur stratégie de choix d'action du joueur
     * @param hasard          générateur aléatoire injecté
     */
    public Combat(Joueur joueur, Personnage adversaire,
                  SelecteurAction selecteurJoueur, Hasard hasard) {
        this(extrairePersonnage(joueur), adversaire, selecteurJoueur,
                new SelecteurActionAleatoire(hasard), hasard);
    }

    /**
     * Combat opposant deux personnages, avec une stratégie pour chacun.
     * Ce constructeur est la surcharge complète utilisée par le premier.
     *
     * @param premier          premier combattant
     * @param second           second combattant
     * @param selecteurPremier stratégie du premier combattant
     * @param selecteurSecond  stratégie du second combattant
     * @param hasard           générateur aléatoire injecté
     */
    public Combat(Personnage premier, Personnage second,
                  SelecteurAction selecteurPremier, SelecteurAction selecteurSecond,
                  Hasard hasard) {
        if (premier == null || second == null) {
            throw new IllegalArgumentException("Les deux combattants sont obligatoires.");
        }
        if (premier == second) {
            throw new IllegalArgumentException("Un personnage ne peut pas se combattre lui-meme.");
        }
        if (selecteurPremier == null || selecteurSecond == null) {
            throw new IllegalArgumentException("Les deux selecteurs d'action sont obligatoires.");
        }
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        this.combattants = new ArrayList<Personnage>();
        this.combattants.add(premier);
        this.combattants.add(second);
        this.selecteurs = new ArrayList<SelecteurAction>();
        this.selecteurs.add(selecteurPremier);
        this.selecteurs.add(selecteurSecond);
        this.hasard = hasard;
        this.nombreTours = 0;
        this.journal = new ArrayList<String>();
        this.initialise = false;
        this.combattantCourant = 0;
        this.resultat = null;
    }

    /**
     * Déroule le combat jusqu'à la défaite d'un des deux personnages.
     *
     * <p>Méthode historique utilisée par la console. Elle délègue maintenant
     * au mode tour-par-tour : les règles ne sont écrites qu'une seule fois.</p>
     *
     * @return résultat complet du combat
     */
    public ResultatCombat demarrer() {
        initialiser();
        while (!estTermine()) {
            Personnage attaquant = getAttaquantCourant();
            SelecteurAction selecteur = selecteurs.get(combattantCourant);
            ActionCombat action = selecteur.choisirAction(attaquant);
            Competence competence = null;
            if (action == ActionCombat.COMPETENCE_SPECIALE) {
                // La console demande encore le détail de la compétence : son
                // contrat SelecteurAction reste inchangé. Le moteur vérifie
                // ensuite la compétence réellement utilisée par la classe.
                competence = selecteur.choisirCompetence(attaquant);
            }
            jouerTour(action, competence);
        }
        return getResultat();
    }

    /**
     * Prépare un nouveau combat tour-par-tour : réinitialise le journal, les
     * utilisations de compétences et le compteur de tours.
     */
    public void initialiser() {
        if (!combattants.get(0).estVivant() || !combattants.get(1).estVivant()) {
            throw new IllegalStateException("Un des combattants est deja vaincu.");
        }
        journal.clear();
        nombreTours = 0;
        resultat = null;
        combattantCourant = 0;
        initialise = true;
        for (Personnage combattant : combattants) {
            reinitialiserCompetences(combattant);
        }
    }

    /**
     * Joue le tour courant avec une action déjà choisie.
     *
     * <p>Cette surcharge permet à une interface graphique de avancer tour par
     * tour sans que le moteur ne bloque en attendant une saisie clavier. Les
     * règles d'application restent exactement celles du combat console.</p>
     *
     * @param action     action du combattant courant
     * @param competence compétence proposée par un {@link SelecteurAction},
     *                   ignorée au profit de la compétence signature de la classe
     * @return lignes ajoutées au journal pour ce tour
     */
    public List<String> jouerTour(ActionCombat action, Competence competence) {
        verifierInitialise();
        if (estTermine()) {
            throw new IllegalStateException("Le combat est deja termine.");
        }
        if (action == null) {
            throw new IllegalArgumentException("L'action est obligatoire.");
        }

        int debut = journal.size();
        Personnage attaquant = getAttaquantCourant();
        Personnage cible = getCibleCourante();
        Competence competenceUtilisee = appliquerAction(attaquant, cible, action);
        reduireCooldowns(attaquant, competenceUtilisee);
        attaquant.regenererEndurance();
        nombreTours++;

        if (estTermine()) {
            resultat = terminer();
        } else {
            combattantCourant = 1 - combattantCourant;
        }
        return Collections.unmodifiableList(new ArrayList<String>(journal.subList(debut, journal.size())));
    }

    /** @return {@code true} si le premier élément de {@link #combattants} doit jouer */
    public boolean estTourPremier() {
        verifierInitialise();
        return combattantCourant == 0;
    }

    /** @return combattant qui doit jouer le tour courant */
    public Personnage getAttaquantCourant() {
        verifierInitialise();
        return combattants.get(combattantCourant);
    }

    /** @return cible du tour courant */
    public Personnage getCibleCourante() {
        verifierInitialise();
        return combattants.get(1 - combattantCourant);
    }

    /** @return {@code true} dès qu'un des deux personnages n'a plus de PV */
    public boolean estTermine() {
        return !combattants.get(0).estVivant() || !combattants.get(1).estVivant();
    }

    /** @return résultat disponible uniquement après la fin du combat */
    public ResultatCombat getResultat() {
        return resultat;
    }

    /** @return nombre de tours déjà joués */
    public int getNombreTours() {
        return nombreTours;
    }

    /**
     * @return journal non modifiable des actions du combat
     */
    public List<String> getJournal() {
        return Collections.unmodifiableList(journal);
    }

    /**
     * Applique une action en utilisant uniquement les règles du modèle.
     *
     * @param attaquant combattant courant
     * @param cible     adversaire direct
     * @param action    action validée par le moteur
     * @return compétence signature utilisée, ou {@code null} pour une action simple
     */
    private Competence appliquerAction(Personnage attaquant, Personnage cible, ActionCombat action) {
        if (!attaquant.estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas agir.");
        }
        switch (action) {
            case ATTAQUER:
                // Dispatch polymorphique réel : on appelle attaquer(Personnage)
                // sur une référence abstraite. Le Hasard injecté est lié juste
                // avant l'appel (et libéré après) pour que la classe concrète
                // l'utilise sans recourir à un générateur global.
                attaquant.definirHasardAttaque(hasard);
                int degats;
                try {
                    degats = attaquant.attaquer(cible);
                } finally {
                    attaquant.definirHasardAttaque(null);
                }
                journal.add(attaquant.getNom() + " attaque " + cible.getNom()
                        + " et inflige " + degats + " degats.");
                return null;

            case DEFENDRE:
                attaquant.seDefendre();
                journal.add(attaquant.getNom() + " se defend.");
                return null;

            case COMPETENCE_SPECIALE:
                Competence competence = attaquant.getCompetenceSpeciale();
                if (competence == null) {
                    throw new IllegalStateException("Aucune competence speciale disponible.");
                }
                if (!attaquant.peutUtiliserCompetence(competence)) {
                    throw new IllegalStateException("Competence speciale indisponible : ressources, "
                            + "mana, usages ou cooldown insuffisants pour " + competence.getNom() + ".");
                }
                int pvAttaquantAvant = attaquant.getPointsVie();
                int pvCibleAvant = cible.getPointsVie();
                attaquant.utiliserCompetenceSpeciale(cible);
                int soin = attaquant.getPointsVie() - pvAttaquantAvant;
                int degatsSpeciaux = pvCibleAvant - cible.getPointsVie();
                String effet;
                if (soin > 0) {
                    effet = " sur lui-meme : " + soin + " PV rendus";
                } else {
                    effet = " contre " + cible.getNom() + " : " + degatsSpeciaux + " degats";
                }
                journal.add(attaquant.getNom() + " utilise " + competence.getNom() + effet
                        + ". Cooldown : " + competence.getCooldownRestant() + " tour(s).");
                return competence;

            case SOIGNER:
                if (!(attaquant instanceof Soignable)) {
                    throw new IllegalStateException(attaquant.getNom()
                            + " ne sait pas se soigner.");
                }
                Soignable soigneur = (Soignable) attaquant;
                if (!soigneur.peutSoigner(attaquant)) {
                    throw new IllegalStateException("Soin impossible pour " + attaquant.getNom() + ".");
                }
                int soinSimple = soigneur.soigner(attaquant);
                journal.add(attaquant.getNom() + " se soigne de " + soinSimple + " PV.");
                return null;

            default:
                throw new IllegalStateException("Action non prise en charge : " + action);
        }
    }

    /**
     * Fait avancer le cooldown d'un tour pour le combattant qui vient d'agir.
     * La compétence utilisée pendant ce tour est exclue : son cooldown vient
     * d'être déclenché et ne doit donc pas être réduit deux fois.
     */
    private static void reduireCooldowns(Personnage personnage, Competence competenceUtilisee) {
        for (Competence competence : personnage.getCompetences()) {
            if (competence != competenceUtilisee) {
                competence.reduireCooldown();
            }
        }
    }

    private void verifierInitialise() {
        if (!initialise) {
            throw new IllegalStateException("Le combat doit etre initialise avant de jouer.");
        }
    }

    /**
     * Construit le résultat final et attribue l'expérience au vainqueur.
     * L'expérience est calculée avant le {@link ResultatCombat} afin que le
     * booléen de montée de niveau soit exact dans le rapport.
     */
    private ResultatCombat terminer() {
        Personnage premierCombattant = combattants.get(0);
        Personnage secondCombattant = combattants.get(1);
        Personnage vainqueur = premierCombattant.estVivant() ? premierCombattant : secondCombattant;
        Personnage perdant = (vainqueur == premierCombattant) ? secondCombattant : premierCombattant;

        int experience = ConstantesJeu.EXPERIENCE_DE_BASE
                + ConstantesJeu.EXPERIENCE_PAR_NIVEAU_ENNEMI * perdant.getNiveau();
        boolean monteeDeNiveau = vainqueur.ajouterExperience(experience);

        return new ResultatCombat(vainqueur, perdant, nombreTours,
                experience, monteeDeNiveau, journal);
    }

    private static void reinitialiserCompetences(Personnage personnage) {
        for (Competence competence : personnage.getCompetences()) {
            competence.reinitialiser();
        }
    }

    private static Personnage extrairePersonnage(Joueur joueur) {
        if (joueur == null) {
            throw new IllegalArgumentException("Le joueur est obligatoire.");
        }
        Personnage personnage = joueur.getPersonnage();
        if (personnage == null) {
            throw new IllegalArgumentException("Le joueur doit posseder un personnage.");
        }
        return personnage;
    }
}
