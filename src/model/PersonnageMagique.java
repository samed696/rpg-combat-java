package model;

import interfaces.Magique;
import util.ConstantesJeu;

/**
 * Classe abstraite intermédiaire qui regroupe la gestion du mana.
 *
 * <p>Elle assure l'héritage de niveau 3 :
 * {@code Personnage -> PersonnageMagique -> Mage}.
 * Elle implémente {@link Magique} une fois pour toutes ; {@code Mage} n'a
 * qu'à fournir ses statistiques et ses sorts.</p>
 */
public abstract class PersonnageMagique extends Personnage implements Magique {

    private int mana;
    private int manaMax;

    /**
     * @param nom         nom du personnage
     * @param pointsVieMax points de vie maximum
     * @param force       force de base
     * @param defense     défense de base
     * @param manaMax     mana maximum
     */
    protected PersonnageMagique(String nom, int pointsVieMax, int force, int defense, int manaMax) {
        super(nom, pointsVieMax, force, defense, ConstantesJeu.ENDURANCE_DE_BASE);
        if (manaMax < 1) {
            throw new IllegalArgumentException("Le mana maximum doit etre positif.");
        }
        this.manaMax = manaMax;
        this.mana = manaMax;
    }

    @Override
    public int getMana() {
        return mana;
    }

    @Override
    public int getManaMax() {
        return manaMax;
    }

    @Override
    public boolean peutLancerSort(Competence sort) {
        if (sort == null) {
            return false;
        }
        return sort.getTypeRessource() == TypeRessource.MANA && sort.peutEtreUtilisee(mana);
    }

    @Override
    public int lancerSort(Competence sort, Personnage cible) {
        if (!peutLancerSort(sort)) {
            throw new IllegalStateException("Sort indisponible : mana, cooldown ou utilisations insuffisants.");
        }
        verifierCibleCompetence(cible);
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas lancer de sort.");
        }
        int degats = frapperAvecCompetence(cible, sort, false);
        consommerMana(sort.getCout());
        sort.consommerUtilisation();
        sort.declencherCooldown();
        return degats;
    }

    /**
     * Surcharge de {@link Personnage#peutUtiliser(Competence)} :
     * un personnage magique peut utiliser une compétence MANA en plus de l'endurance.
     */
    @Override
    protected boolean peutUtiliser(Competence competence) {
        if (competence != null && competence.getTypeRessource() == TypeRessource.MANA) {
            return competence.peutEtreUtilisee(mana);
        }
        return super.peutUtiliser(competence);
    }

    /** Consomme le mana d'un sort après vérification. */
    protected void consommerMana(int montant) {
        if (montant < 0) {
            throw new IllegalArgumentException("La consommation de mana ne peut pas etre negative.");
        }
        if (montant > mana) {
            throw new IllegalStateException("Mana insuffisant.");
        }
        this.mana -= montant;
    }
}
