package gui;

import model.DifficulteIA;
import model.Joueur;
import model.Personnage;
import service.HistoriqueCombat;

/**
 * État partagé de l'application graphique.
 *
 * <p>Le contrôleur principal ({@link MainFrame}) y conserve le personnage créé
 * par {@link NouvellePartiePanel}, l'identité du joueur et l'unique
 * {@link HistoriqueCombat} de la session. Le contrôleur de combat peut ainsi
 * enregistrer ses résultats sans dépendre de l'écran de création ni du menu.</p>
 *
 * <p>Cette classe ne contient aucune règle de jeu : elle conserve des références
 * vers des objets déjà construits par la fabrique et par les services.</p>
 */
public final class GameState {

    private final HistoriqueCombat historique;
    private Joueur joueur;
    private Personnage personnage;
    private DifficulteIA difficulteIA = DifficulteIA.NORMAL;

    /** Crée un état avec un historique de combat unique pour toute la session. */
    public GameState() {
        this.historique = new HistoriqueCombat();
    }

    /** @return historique partagé des combats de la session graphique */
    public HistoriqueCombat getHistorique() {
        return historique;
    }

    /** @return joueur courant, ou {@code null} avant la première création */
    public Joueur getJoueur() {
        return joueur;
    }

    /** @return personnage courant, ou {@code null} si aucune création n'a été validée */
    public Personnage getPersonnage() {
        return personnage;
    }

    /**
     * Enregistre le personnage créé.
     *
     * <p>Le joueur est créé une seule fois : un nouveau personnage remplace
     * l'ancien sur ce joueur, sans réinitialiser son palmarès. C'est le même
     * comportement que celui de la version console.</p>
     *
     * @param personnage personnage validé, non {@code null}
     */
    public void setPersonnage(Personnage personnage) {
        if (personnage == null) {
            throw new IllegalArgumentException("Le personnage est obligatoire.");
        }
        this.personnage = personnage;
        if (joueur == null) {
            joueur = new Joueur(personnage.getNom(), personnage);
        } else {
            joueur.definirPersonnage(personnage);
        }
    }

    /** @return difficulté de l'IA pour le prochain combat */
    public DifficulteIA getDifficulteIA() {
        return difficulteIA;
    }

    /**
     * Enregistre la difficulté choisie dans le menu.
     *
     * @param difficulte nouvelle difficulté, non {@code null}
     */
    public void setDifficulteIA(DifficulteIA difficulte) {
        if (difficulte == null) {
            throw new IllegalArgumentException("La difficulte est obligatoire.");
        }
        this.difficulteIA = difficulte;
    }

    /** @return {@code true} si un personnage a déjà été créé */
    public boolean aPersonnage() {
        return personnage != null;
    }
}
