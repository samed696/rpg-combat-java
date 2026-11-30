package model;

import combat.ResultatCombat;
import util.Validateurs;

/**
 * Représente l'identité du joueur humain, distincte de son personnage.
 *
 * <p>Cette séparation permet de conserver un pseudo et un palmarès
 * même si le joueur change de personnage entre deux parties.</p>
 *
 * <p>Le palmarès est mis à jour par {@link #enregistrerResultat(ResultatCombat)},
 * appelé par l'historique des combats.</p>
 */
public class Joueur {

    private String pseudo;
    private Personnage personnage;
    private int victoires;
    private int defaites;

    /** Crée un joueur sans personnage pour l'instant. */
    public Joueur(String pseudo) {
        this.pseudo = Validateurs.texteObligatoire(pseudo);
        this.personnage = null;
        this.victoires = 0;
        this.defaites = 0;
    }

    /** Crée un joueur avec son personnage (surcharge). */
    public Joueur(String pseudo, Personnage personnage) {
        this(pseudo);
        definirPersonnage(personnage);
    }

    /** Remplace ou attribue le personnage du joueur. */
    public void definirPersonnage(Personnage personnage) {
        if (personnage == null) {
            throw new IllegalArgumentException("Le personnage est obligatoire.");
        }
        this.personnage = personnage;
    }

    /**
     * Met à jour le palmarès d'après le résultat d'un combat.
     *
     * @param resultat résultat du combat
     */
    public void enregistrerResultat(ResultatCombat resultat) {
        if (resultat == null) {
            throw new IllegalArgumentException("Le resultat est obligatoire.");
        }
        if (resultat.getVainqueur() == personnage) {
            victoires++;
        } else {
            defaites++;
        }
    }

    public String getPseudo() {
        return pseudo;
    }

    public Personnage getPersonnage() {
        return personnage;
    }

    public int getVictoires() {
        return victoires;
    }

    public int getDefaites() {
        return defaites;
    }

    @Override
    public String toString() {
        return pseudo + " - " + victoires + " victoire(s), " + defaites + " defaite(s)";
    }
}
