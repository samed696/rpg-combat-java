package gui;

/**
 * Données en lecture seule décrivant un combattant dans l'écran de combat.
 *
 * <p>Le contrôleur construit cet objet à partir du vrai {@code Personnage}.
 * La vue se contente d'afficher ces valeurs : aucune règle de jeu n'est
 * recalculée dans Swing.</p>
 */
public final class EtatCombattant {

    private final String nom;
    private final String classe;
    private final String pointsVie;
    private final int pourcentageVie;
    private final String nomRessource;
    private final String ressource;
    private final int pourcentageRessource;
    private final String competence;
    private final int niveau;
    private final String informations;

    EtatCombattant(String nom, String classe, String pointsVie, int pourcentageVie,
                   String nomRessource, String ressource, int pourcentageRessource,
                   String competence, int niveau, String informations) {
        this.nom = nom;
        this.classe = classe;
        this.pointsVie = pointsVie;
        this.pourcentageVie = pourcentageVie;
        this.nomRessource = nomRessource;
        this.ressource = ressource;
        this.pourcentageRessource = pourcentageRessource;
        this.competence = competence;
        this.niveau = niveau;
        this.informations = informations;
    }

    public String getNom() {
        return nom;
    }

    public String getClasse() {
        return classe;
    }

    public String getPointsVie() {
        return pointsVie;
    }

    public int getPourcentageVie() {
        return pourcentageVie;
    }

    public String getNomRessource() {
        return nomRessource;
    }

    public String getRessource() {
        return ressource;
    }

    public int getPourcentageRessource() {
        return pourcentageRessource;
    }

    public String getCompetence() {
        return competence;
    }

    /** @return niveau réel du personnage */
    public int getNiveau() {
        return niveau;
    }

    /** @return informations complémentaires (arme réellement équipée) */
    public String getInformations() {
        return informations;
    }
}
