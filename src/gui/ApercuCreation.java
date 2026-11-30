package gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Données en lecture seule envoyées par le contrôleur à la vue de création.
 *
 * <p>La vue n'a ainsi jamais besoin d'appeler directement les classes du
 * modèle : elle affiche des valeurs déjà calculées par le contrôleur à partir
 * du vrai {@code Personnage} fourni par {@code FabriquePersonnage}.</p>
 */
public final class ApercuCreation {

    private final String nom;
    private final String classe;
    private final String description;
    private final String imageClasse;
    private final String arme;
    private final int pointsVie;
    private final int pointsVieMax;
    private final int attaque;
    private final int defense;
    private final String ressource;
    private final List<String> competences;
    private final boolean nomValide;

    ApercuCreation(String nom, String classe, String description, String imageClasse,
                   String arme, int pointsVie, int pointsVieMax, int attaque, int defense,
                   String ressource, List<String> competences, boolean nomValide) {
        this.nom = nom;
        this.classe = classe;
        this.description = description;
        this.imageClasse = imageClasse;
        this.arme = arme;
        this.pointsVie = pointsVie;
        this.pointsVieMax = pointsVieMax;
        this.attaque = attaque;
        this.defense = defense;
        this.ressource = ressource;
        this.competences = Collections.unmodifiableList(new ArrayList<String>(competences));
        this.nomValide = nomValide;
    }

    public String getNom() {
        return nom;
    }

    public String getClasse() {
        return classe;
    }

    public String getDescription() {
        return description;
    }

    public String getImageClasse() {
        return imageClasse;
    }

    public String getArme() {
        return arme;
    }

    public int getPointsVie() {
        return pointsVie;
    }

    public int getPointsVieMax() {
        return pointsVieMax;
    }

    public int getAttaque() {
        return attaque;
    }

    public int getDefense() {
        return defense;
    }

    public String getRessource() {
        return ressource;
    }

    public List<String> getCompetences() {
        return competences;
    }

    public boolean isNomValide() {
        return nomValide;
    }
}
