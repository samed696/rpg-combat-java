package model;

import util.Validateurs;

/**
 * Une arme simple, sans état complexe : elle ajoute des bonus aux attaques
 * et à la défense de son porteur.
 */
public class Arme {

    private final String nom;
    private final int bonusAttaque;
    private final int bonusDefense;

    /**
     * Constructeur simplifié : arme sans bonus.
     *
     * @param nom nom de l'arme
     */
    public Arme(String nom) {
        this(nom, 0, 0);
    }

    /**
     * Constructeur complet (surcharge du précédent).
     *
     * @param nom          nom de l'arme
     * @param bonusAttaque bonus ajouté aux dégâts
     * @param bonusDefense bonus ajouté à la défense
     */
    public Arme(String nom, int bonusAttaque, int bonusDefense) {
        this.nom = Validateurs.texteObligatoire(nom);
        if (bonusAttaque < 0 || bonusDefense < 0) {
            throw new IllegalArgumentException("Les bonus d'une arme ne peuvent pas etre negatifs.");
        }
        this.bonusAttaque = bonusAttaque;
        this.bonusDefense = bonusDefense;
    }

    public String getNom() {
        return nom;
    }

    public int getBonusAttaque() {
        return bonusAttaque;
    }

    public int getBonusDefense() {
        return bonusDefense;
    }

    @Override
    public String toString() {
        return nom + " (+" + bonusAttaque + " attaque, +" + bonusDefense + " defense)";
    }
}
