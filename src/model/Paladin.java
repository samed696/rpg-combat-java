package model;

import interfaces.Soignable;
import util.Hasard;

/**
 * Guerrier pieux capable de soigner grâce à la foi.
 *
 * <p><strong>Troisième niveau d'héritage :</strong>
 * {@code Personnage -> Guerrier -> Paladin}. Ce niveau est naturel :
 * un paladin est un guerrier auquel on ajoute une ressource sacrée
 * et la capacité de soigner.</p>
 *
 * <p>Il implémente {@link Soignable} avec un fonctionnement différent de
 * {@code Mage} : ici, le soin consomme de la foi et non du mana.</p>
 */
public class Paladin extends Guerrier implements Soignable {

    private static final String ARME_NOM = "Epee sacree";
    private static final int ARME_ATTAQUE = 3;
    private static final int ARME_DEFENSE = 2;
    private static final int BONUS_CLASSE_SUPPLEMENTAIRE = 1;

    private static final String COMPETENCE_SIGNATURE = "Soin sacré";
    private static final String COMPETENCE_SOIN = "Priere de soin";
    private static final int FOI_DE_BASE = 3;

    private int foi;
    private int foiMax;

    /** Crée un paladin avec trois points de foi. */
    public Paladin(String nom) {
        this(nom, FOI_DE_BASE);
    }

    /**
     * Crée un paladin avec une réserve de foi choisie (surcharge).
     *
     * @param nom    nom du paladin
     * @param foiMax réserve maximale de foi
     */
    public Paladin(String nom, int foiMax) {
        super(nom, new Arme(ARME_NOM, ARME_ATTAQUE, ARME_DEFENSE));
        if (foiMax < 1) {
            throw new IllegalArgumentException("La foi maximum doit etre positive.");
        }
        this.foiMax = foiMax;
        this.foi = foiMax;
        ajouterCompetence(new Competence(
                COMPETENCE_SIGNATURE,
                "Rend une partie de ses PV par la foi, 5 mana, 3 tours de cooldown.",
                12,
                1,
                TypeRessource.FOI,
                2,
                TypeCompetence.SOIN,
                5,
                3));
        ajouterCompetence(new Competence(
                COMPETENCE_SOIN,
                "Rend des points de vie par une priere.",
                12,
                1,
                TypeRessource.FOI,
                2,
                TypeCompetence.SOIN));
    }

    @Override
    public String getClasse() {
        return "Paladin";
    }

    /**
     * Redéfinition du hook : le paladin garde le bonus du guerrier
     * et y ajoute son propre bonus sacré.
     */
    @Override
    protected int calculerBonusClasse() {
        return super.calculerBonusClasse() + BONUS_CLASSE_SUPPLEMENTAIRE;
    }

    /**
     * Redéfinition polymorphe de l'attaque normale : délègue au calcul commun.
     * Le paladin conserve le bonus du guerrier et son bonus sacré via le hook.
     */
    @Override
    public int attaquer(Personnage cible) {
        return super.attaquer(cible);
    }

    /**
     * Surcharge appelée par le moteur de combat : le générateur injecté est
     * transmis au calcul commun du guerrier, sans duplication des dégâts.
     */
    @Override
    public int attaquer(Personnage cible, Hasard hasard) {
        return super.attaquer(cible, hasard);
    }

    /**
     * Surcharge de la vérification des ressources : la foi est acceptée
     * en plus de l'endurance héritée de Guerrier.
     */
    @Override
    protected boolean peutUtiliser(Competence competence) {
        if (competence != null && competence.getTypeRessource() == TypeRessource.FOI) {
            return competence.peutEtreUtilisee(foi);
        }
        return super.peutUtiliser(competence);
    }

    @Override
    public Competence getCompetenceSpeciale() {
        return trouverCompetence(COMPETENCE_SIGNATURE);
    }

    /**
     * Soin sacré : contrairement aux autres classes, la compétence signature du
     * Paladin se applique à lui-même et non à la cible du tour.
     */
    @Override
    public void utiliserCompetenceSpeciale(Personnage cible) {
        Competence soinSacre = getCompetenceSpeciale();
        if (soinSacre == null) {
            throw new IllegalStateException("Competence Soin sacré introuvable.");
        }
        verifierUtilisationCompetence(cible, soinSacre);
        consommerFoi(soinSacre.getCout());
        soinSacre.consommerUtilisation();
        consommerManaCompetence(soinSacre);
        soinSacre.declencherCooldown();
        appliquerSoin(this, soinSacre.getPuissance());
    }

    @Override
    public boolean peutSoigner(Personnage cible) {
        Competence priere = trouverCompetence(COMPETENCE_SOIN);
        return cible != null
                && cible.estVivant()
                && cible.getPointsVie() < cible.getPointsVieMax()
                && priere != null
                && priere.peutEtreUtilisee(foi);
    }

    @Override
    public int soigner(Personnage cible) {
        if (!peutSoigner(cible)) {
            throw new IllegalStateException("Soin impossible : cible pleine de vie, vaincue ou foi insuffisante.");
        }
        Competence priere = trouverCompetence(COMPETENCE_SOIN);
        consommerFoi(priere.getCout());
        priere.consommerUtilisation();
        return appliquerSoin(cible, priere.getPuissance());
    }

    private void consommerFoi(int montant) {
        if (montant < 0) {
            throw new IllegalArgumentException("La consommation de foi ne peut pas etre negative.");
        }
        if (montant > foi) {
            throw new IllegalStateException("Foi insuffisante.");
        }
        this.foi -= montant;
    }

    public int getFoi() {
        return foi;
    }

    public int getFoiMax() {
        return foiMax;
    }

    @Override
    public String toString() {
        return "Paladin " + getNom() + " (PV " + getPointsVie() + "/" + getPointsVieMax()
                + ", foi " + foi + "/" + foiMax + ")";
    }
}
