package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import combat.ResultatCombat;
import model.Joueur;

/**
 * Historique des combats en mémoire.
 *
 * <p>Aucune base de données n'est utilisée : la liste est simplement conservée
 * pendant la session de jeu, conformément aux restrictions du projet.</p>
 */
public class HistoriqueCombat {

    private final List<ResultatCombat> combats;

    public HistoriqueCombat() {
        this.combats = new ArrayList<ResultatCombat>();
    }

    /** Ajoute un résultat à l'historique. */
    public void ajouter(ResultatCombat resultat) {
        if (resultat == null) {
            throw new IllegalArgumentException("Le resultat est obligatoire.");
        }
        combats.add(resultat);
    }

    /**
     * Surcharge de {@link #ajouter(ResultatCombat)} : met aussi à jour
     * le palmarès du joueur concerné.
     *
     * @param joueur   joueur dont il faut mettre à jour le palmarès
     * @param resultat résultat du combat
     */
    public void ajouter(Joueur joueur, ResultatCombat resultat) {
        if (joueur == null) {
            throw new IllegalArgumentException("Le joueur est obligatoire.");
        }
        joueur.enregistrerResultat(resultat);
        ajouter(resultat);
    }

    /**
     * @return liste non modifiable des combats (encapsulation défensive)
     */
    public List<ResultatCombat> getCombats() {
        return Collections.unmodifiableList(combats);
    }

    /** @return résumé de tous les combats enregistrés */
    public String getResume() {
        if (combats.isEmpty()) {
            return "Aucun combat enregistre.";
        }
        StringBuilder resume = new StringBuilder();
        for (int i = 0; i < combats.size(); i++) {
            resume.append("Combat n°").append(i + 1).append(" : ")
                    .append(combats.get(i).getVainqueur()).append(" contre ")
                    .append(combats.get(i).getPerdant())
                    .append(" en ").append(combats.get(i).getNombreTours()).append(" tours")
                    .append(System.lineSeparator());
        }
        return resume.toString();
    }
}
