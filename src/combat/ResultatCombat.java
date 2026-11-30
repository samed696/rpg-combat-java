package combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import model.Personnage;

/**
 * Résultat immuable d'un combat.
 *
 * <p>Cette classe ne contient aucune logique de tour : elle décrit uniquement
 * ce qui s'est passé. Le moteur {@link Combat} la construit en fin de combat,
 * puis la console décide de l'afficher.</p>
 */
public class ResultatCombat {

    private final Personnage vainqueur;
    private final Personnage perdant;
    private final int nombreTours;
    private final int experienceGagnee;
    private final boolean monteeDeNiveau;
    private final List<String> journal;

    /**
     * @param vainqueur        personnage survivant
     * @param perdant          personnage vaincu
     * @param nombreTours      nombre de tours joués
     * @param experienceGagnee expérience attribuée au vainqueur
     * @param monteeDeNiveau   {@code true} si le vainqueur a gagné un niveau
     * @param journal          lignes décrivant les actions du combat
     */
    public ResultatCombat(Personnage vainqueur, Personnage perdant, int nombreTours,
                          int experienceGagnee, boolean monteeDeNiveau, List<String> journal) {
        if (vainqueur == null) {
            throw new IllegalArgumentException("Le vainqueur est obligatoire.");
        }
        if (perdant == null) {
            throw new IllegalArgumentException("Le perdant est obligatoire.");
        }
        if (nombreTours < 0) {
            throw new IllegalArgumentException("Le nombre de tours ne peut pas etre negatif.");
        }
        if (experienceGagnee < 0) {
            throw new IllegalArgumentException("L'experience gagnee ne peut pas etre negative.");
        }
        if (journal == null) {
            throw new IllegalArgumentException("Le journal est obligatoire.");
        }
        this.vainqueur = vainqueur;
        this.perdant = perdant;
        this.nombreTours = nombreTours;
        this.experienceGagnee = experienceGagnee;
        this.monteeDeNiveau = monteeDeNiveau;
        // Copie défensive : une liste non modifiable protège l'immuabilité du résultat.
        this.journal = Collections.unmodifiableList(new ArrayList<String>(journal));
    }

    public Personnage getVainqueur() {
        return vainqueur;
    }

    public Personnage getPerdant() {
        return perdant;
    }

    public int getNombreTours() {
        return nombreTours;
    }

    public int getExperienceGagnee() {
        return experienceGagnee;
    }

    public boolean isMonteeDeNiveau() {
        return monteeDeNiveau;
    }

    public List<String> getJournal() {
        return journal;
    }

    /**
     * Construit un rapport lisible. L'affichage reste à la charge de la console :
     * cette méthode retourne une chaîne, elle n'écrit rien dans {@code System.out}.
     *
     * @return résumé du combat
     */
    public String getResume() {
        StringBuilder resume = new StringBuilder();
        String ligne = System.lineSeparator();
        resume.append("=== RESULTAT DU COMBAT ===").append(ligne);
        resume.append("Vainqueur : ").append(vainqueur).append(ligne);
        resume.append("Perdant   : ").append(perdant).append(ligne);
        resume.append("Tours     : ").append(nombreTours).append(ligne);
        resume.append("Experience gagnee : ").append(experienceGagnee).append(ligne);
        resume.append("Montee de niveau  : ").append(monteeDeNiveau ? "oui" : "non").append(ligne);
        resume.append("--- Deroulement ---").append(ligne);
        for (String action : journal) {
            resume.append(action).append(ligne);
        }
        return resume.toString();
    }
}
