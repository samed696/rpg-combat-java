package model;

import interfaces.Soignable;
import util.ConstantesJeu;
import util.Hasard;

/**
 * Lanceur de sorts : utilise le mana fourni par {@link PersonnageMagique}.
 *
 * <p>Il implémente {@link Soignable} avec le mana, tandis que {@code Paladin}
 * implémente la même interface avec la foi : même contrat, ressources différentes.</p>
 */
public class Mage extends PersonnageMagique implements Soignable {

    private static final int PV_MALUS = 15;
    private static final int DEFENSE_MALUS = 2;
    private static final int BONUS_CLASSE = 1;
    private static final int MANA_DE_BASE = 40;

    private static final String ARME_NOM = "Baton";
    private static final int ARME_ATTAQUE = 1;

    private static final String SORT_ATTAQUE = "Boule de feu";
    private static final String SORT_SOIN = "Soin magique";

    /** Crée un mage avec 40 points de mana. */
    public Mage(String nom) {
        this(nom, MANA_DE_BASE);
    }

    /** Crée un mage avec une réserve de mana choisie (surcharge). */
    public Mage(String nom, int manaMax) {
        super(nom,
                ConstantesJeu.POINTS_VIE_DE_BASE - PV_MALUS,
                ConstantesJeu.FORCE_DE_BASE,
                ConstantesJeu.DEFENSE_DE_BASE - DEFENSE_MALUS,
                manaMax);
        equiperArme(new Arme(ARME_NOM, ARME_ATTAQUE, 0));
        ajouterCompetence(new Competence(
                SORT_ATTAQUE,
                "Projette des flammes alimentees par le mana, 6 mana, 3 tours de cooldown.",
                10,
                6,
                TypeRessource.MANA,
                3,
                TypeCompetence.ATTAQUE,
                6,
                3));
        ajouterCompetence(new Competence(
                SORT_SOIN,
                "Rend des points de vie grace au mana.",
                14,
                5,
                TypeRessource.MANA,
                2,
                TypeCompetence.SOIN));
    }

    @Override
    public String getClasse() {
        return "Mage";
    }

    @Override
    protected int calculerBonusClasse() {
        return BONUS_CLASSE;
    }

    /**
     * Redéfinition polymorphe de l'attaque normale : délègue au calcul commun.
     * Le bonus propre au mage est toujours fourni par calculerBonusClasse().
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
        return trouverCompetence(SORT_ATTAQUE);
    }

    @Override
    public void utiliserCompetenceSpeciale(Personnage cible) {
        Competence bouleDeFeu = getCompetenceSpeciale();
        if (bouleDeFeu == null) {
            throw new IllegalStateException("Sort Boule de feu introuvable.");
        }
        lancerSort(bouleDeFeu, cible);
    }

    @Override
    public boolean peutSoigner(Personnage cible) {
        Competence soin = trouverCompetence(SORT_SOIN);
        return cible != null
                && cible.estVivant()
                && cible.getPointsVie() < cible.getPointsVieMax()
                && peutLancerSort(soin);
    }

    @Override
    public int soigner(Personnage cible) {
        if (!peutSoigner(cible)) {
            throw new IllegalStateException("Soin impossible : cible pleine de vie, vaincue ou mana insuffisant.");
        }
        Competence soin = trouverCompetence(SORT_SOIN);
        consommerMana(soin.getCout());
        soin.consommerUtilisation();
        return appliquerSoin(cible, soin.getPuissance());
    }

    @Override
    public String toString() {
        return "Mage " + getNom() + " (PV " + getPointsVie() + "/" + getPointsVieMax()
                + ", mana " + getMana() + "/" + getManaMax() + ")";
    }
}
