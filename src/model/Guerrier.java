package model;

import util.ConstantesJeu;
import util.Hasard;

/**
 * Combattant spécialisé dans le corps-à-corps.
 *
 * <p>Cette classe concrète fournit une première implémentation de
 * {@link #calculerBonusClasse()} : le Guerrier ajoute un bonus fixe
 * à toutes ses attaques.</p>
 */
public class Guerrier extends Personnage {

    private static final int PV_BONUS = 20;
    private static final int FORCE_BONUS = 4;
    private static final int DEFENSE_BONUS = 2;
    private static final int BONUS_CLASSE = 2;

    private static final String ARME_NOM = "Epee courte";
    private static final int ARME_ATTAQUE = 3;
    private static final int ARME_DEFENSE = 1;

    private static final String COMPETENCE_NOM = "Coup puissant";

    /** Crée un guerrier avec son épée courte par défaut. */
    public Guerrier(String nom) {
        this(nom, new Arme(ARME_NOM, ARME_ATTAQUE, ARME_DEFENSE));
    }

    /**
     * Crée un guerrier avec une arme choisie (surcharge du constructeur).
     *
     * @param nom  nom du guerrier
     * @param arme arme à équiper
     */
    public Guerrier(String nom, Arme arme) {
        super(nom,
                ConstantesJeu.POINTS_VIE_DE_BASE + PV_BONUS,
                ConstantesJeu.FORCE_DE_BASE + FORCE_BONUS,
                ConstantesJeu.DEFENSE_DE_BASE + DEFENSE_BONUS,
                ConstantesJeu.ENDURANCE_DE_BASE);
        if (arme != null) {
            equiperArme(arme);
        }
        ajouterCompetence(new Competence(
                COMPETENCE_NOM,
                "Attaque lourde tres puissante, 6 mana, 2 tours de cooldown.",
                8,
                2,
                TypeRessource.ENDURANCE,
                2,
                TypeCompetence.ATTAQUE,
                6,
                2));
    }

    @Override
    public String getClasse() {
        return "Guerrier";
    }

    @Override
    protected int calculerBonusClasse() {
        return BONUS_CLASSE;
    }

    /**
     * Redéfinition polymorphe de l'attaque normale : délègue au calcul commun.
     * Le bonus propre au guerrier est toujours fourni par calculerBonusClasse().
     */
    @Override
    public int attaquer(Personnage cible) {
        return super.attaquer(cible);
    }

    /**
     * Surcharge appelée par le moteur de combat : le générateur injecté est
     * transmis au calcul commun, sans duplication de la règle de dégâts.
     */
    @Override
    public int attaquer(Personnage cible, Hasard hasard) {
        return super.attaquer(cible, hasard);
    }

    @Override
    public Competence getCompetenceSpeciale() {
        return trouverCompetence(COMPETENCE_NOM);
    }

    @Override
    public void utiliserCompetenceSpeciale(Personnage cible) {
        Competence coup = getCompetenceSpeciale();
        if (coup == null) {
            throw new IllegalStateException("Competence Coup puissant introuvable.");
        }
        verifierUtilisationCompetence(cible, coup);
        consommerEndurance(coup.getCout());
        coup.consommerUtilisation();
        consommerManaCompetence(coup);
        coup.declencherCooldown();
        frapperAvecCompetence(cible, coup, false);
    }

    @Override
    public String toString() {
        return "Guerrier " + getNom() + " (PV " + getPointsVie() + "/" + getPointsVieMax() + ")";
    }
}
