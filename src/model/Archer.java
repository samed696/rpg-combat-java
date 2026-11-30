package model;

import util.ConstantesJeu;
import util.Hasard;

/**
 * Combattant à distance : moins résistant que le guerrier, mais précis.
 *
 * <p>Sa compétence spéciale Tir multiple applique trois impacts distincts qui
 * ignorent la défense adverse.</p>
 */
public class Archer extends Personnage {

    private static final int PV_MALUS = 10;
    private static final int FORCE_BONUS = 3;
    private static final int BONUS_CLASSE = 1;
    private static final int ENDURANCE_BONUS = 2;

    private static final String ARME_NOM = "Arc simple";
    private static final int ARME_ATTAQUE = 2;
    private static final int ARME_DEFENSE = 0;

    private static final String COMPETENCE_NOM = "Tir multiple";
    private static final int NOMBRE_IMPACTS = 3;

    /** Crée un archer avec son arc par défaut. */
    public Archer(String nom) {
        this(nom, new Arme(ARME_NOM, ARME_ATTAQUE, ARME_DEFENSE));
    }

    /** Crée un archer avec une arme choisie (surcharge). */
    public Archer(String nom, Arme arme) {
        super(nom,
                ConstantesJeu.POINTS_VIE_DE_BASE - PV_MALUS,
                ConstantesJeu.FORCE_DE_BASE + FORCE_BONUS,
                ConstantesJeu.DEFENSE_DE_BASE,
                ConstantesJeu.ENDURANCE_DE_BASE + ENDURANCE_BONUS);
        if (arme != null) {
            equiperArme(arme);
        }
        ajouterCompetence(new Competence(
                COMPETENCE_NOM,
                "Trois fleches dans une zone non protegee : ignore la defense.",
                6,
                2,
                TypeRessource.ENDURANCE,
                2,
                TypeCompetence.ATTAQUE,
                5,
                2));
    }

    @Override
    public String getClasse() {
        return "Archer";
    }

    @Override
    protected int calculerBonusClasse() {
        return BONUS_CLASSE;
    }

    /**
     * Redéfinition polymorphe de l'attaque normale : délègue au calcul commun.
     * Le bonus propre à l'archer est toujours fourni par calculerBonusClasse().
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
        Competence tir = getCompetenceSpeciale();
        if (tir == null) {
            throw new IllegalStateException("Competence Tir multiple introuvable.");
        }
        verifierUtilisationCompetence(cible, tir);
        consommerEndurance(tir.getCout());
        tir.consommerUtilisation();
        consommerManaCompetence(tir);
        tir.declencherCooldown();
        frapperPlusieursFoisAvecCompetence(cible, tir, NOMBRE_IMPACTS);
    }

    @Override
    public String toString() {
        return "Archer " + getNom() + " (PV " + getPointsVie() + "/" + getPointsVieMax() + ")";
    }
}
