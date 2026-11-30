package model;

import util.Validateurs;

/**
 * Représente une compétence (attaque spéciale ou soin).
 *
 * <p>Une compétence possède une ressource historique ({@link TypeRessource}),
 * un coût en mana, une limite d'utilisations par combat et un cooldown en
 * tours. Ces contraintes garantissent qu'une compétence spéciale ne peut pas
 * être utilisée n'importe comment.</p>
 *
 * <p>Le cooldown est décrémenté au plus une fois par tour joué par son
 * possesseur ; la compétence qui vient d'être utilisée est exclue de cette
 * décrémentation pour ne pas perdre un tour immédiatement.</p>
 */
public class Competence {

    private final String nom;
    private final String description;
    private final int puissance;
    private final int cout;
    private final TypeRessource typeRessource;
    private final TypeCompetence typeCompetence;
    private final int utilisationsMax;
    private int utilisationsRestantes;
    private final int coutMana;
    private final int cooldownTours;
    private int cooldownRestant;

    /**
     * Constructeur simplifié : compétence physique générique.
     *
     * @param nom       nom de la compétence
     * @param puissance puissance de la compétence
     */
    public Competence(String nom, int puissance) {
        this(nom, "Competence speciale", puissance, 2, TypeRessource.ENDURANCE, 2,
                TypeCompetence.ATTAQUE);
    }

    /**
     * Constructeur complet, utilisé par les classes de personnages.
     *
     * @param nom              nom de la compétence
     * @param description      explication pédagogique affichée au joueur
     * @param puissance        valeur ajoutée aux dégâts ou au soin
     * @param cout             ressource historique consommée à chaque utilisation
     * @param typeRessource    type de ressource (MANA, ENDURANCE ou FOI)
     * @param utilisationsMax  nombre d'utilisations disponibles par combat
     */
    public Competence(String nom, String description, int puissance, int cout,
                      TypeRessource typeRessource, int utilisationsMax) {
        this(nom, description, puissance, cout, typeRessource, utilisationsMax,
                TypeCompetence.ATTAQUE);
    }

    /**
     * Constructeur avec rôle explicite (attaque ou soin).
     *
     * @param nom              nom de la compétence
     * @param description      explication pédagogique affichée au joueur
     * @param puissance        valeur ajoutée aux dégâts ou au soin
     * @param cout             ressource historique consommée à chaque utilisation
     * @param typeRessource    type de ressource (MANA, ENDURANCE ou FOI)
     * @param utilisationsMax  nombre d'utilisations disponibles par combat
     * @param typeCompetence   rôle de la compétence (attaque ou soin)
     */
    public Competence(String nom, String description, int puissance, int cout,
                      TypeRessource typeRessource, int utilisationsMax,
                      TypeCompetence typeCompetence) {
        this(nom, description, puissance, cout, typeRessource, utilisationsMax,
                typeCompetence, typeRessource == TypeRessource.MANA ? cout : 0, 0);
    }

    /**
     * Constructeur complet utilisé par les quatre compétences signatures.
     *
     * <p>Pour une compétence de type {@link TypeRessource#MANA}, le coût en
     * mana est le coût historique : il n'est donc prélevé qu'une seule fois.
     * Pour les autres types, le mana est une ressource supplémentaire.</p>
     *
     * @param nom              nom de la compétence
     * @param description      explication pédagogique affichée au joueur
     * @param puissance        valeur ajoutée aux dégâts ou au soin
     * @param cout             ressource historique consommée à chaque utilisation
     * @param typeRessource    type de ressource (MANA, ENDURANCE ou FOI)
     * @param utilisationsMax  nombre d'utilisations disponibles par combat
     * @param typeCompetence   rôle de la compétence (attaque ou soin)
     * @param coutMana         mana consommé à chaque utilisation réussie
     * @param cooldownTours    nombre de tours du possesseur avant réutilisation
     */
    public Competence(String nom, String description, int puissance, int cout,
                      TypeRessource typeRessource, int utilisationsMax,
                      TypeCompetence typeCompetence, int coutMana, int cooldownTours) {
        this.nom = Validateurs.texteObligatoire(nom);
        this.description = (description == null) ? "" : description.trim();
        if (puissance < 0) {
            throw new IllegalArgumentException("La puissance ne peut pas etre negative.");
        }
        if (cout < 0) {
            throw new IllegalArgumentException("Le cout ne peut pas etre negatif.");
        }
        if (coutMana < 0) {
            throw new IllegalArgumentException("Le cout en mana ne peut pas etre negatif.");
        }
        if (cooldownTours < 0) {
            throw new IllegalArgumentException("Le cooldown ne peut pas etre negatif.");
        }
        if (typeRessource == null) {
            throw new IllegalArgumentException("Le type de ressource est obligatoire.");
        }
        if (typeCompetence == null) {
            throw new IllegalArgumentException("Le type de competence est obligatoire.");
        }
        if (utilisationsMax < 1) {
            throw new IllegalArgumentException("Le nombre d'utilisations doit etre positif.");
        }
        this.puissance = puissance;
        this.cout = cout;
        this.typeRessource = typeRessource;
        this.typeCompetence = typeCompetence;
        this.utilisationsMax = utilisationsMax;
        this.utilisationsRestantes = utilisationsMax;
        this.coutMana = coutMana;
        this.cooldownTours = cooldownTours;
        this.cooldownRestant = 0;
    }

    /**
     * Vérifie les contraintes : ressource suffisante, usages restants et
     * cooldown écoulé.
     *
     * @param ressourceDisponible quantité de ressource possédée par le personnage
     * @return {@code true} si la compétence peut être utilisée
     */
    public boolean peutEtreUtilisee(int ressourceDisponible) {
        return utilisationsRestantes > 0
                && cooldownRestant == 0
                && ressourceDisponible >= cout;
    }

    /** Consomme une utilisation. */
    public void consommerUtilisation() {
        if (utilisationsRestantes <= 0) {
            throw new IllegalStateException("Cette competence n'a plus d'utilisations.");
        }
        utilisationsRestantes--;
    }

    /** Déclenche le cooldown après une utilisation réussie. */
    public void declencherCooldown() {
        this.cooldownRestant = cooldownTours;
    }

    /** Décrémente le cooldown d'un tour, sans jamais passer sous zéro. */
    public void reduireCooldown() {
        if (cooldownRestant > 0) {
            cooldownRestant--;
        }
    }

    /** @return {@code true} tant que la compétence est en cooldown */
    public boolean estEnCooldown() {
        return cooldownRestant > 0;
    }

    /** Réinitialise les utilisations et le cooldown au début d'un nouveau combat. */
    public void reinitialiser() {
        utilisationsRestantes = utilisationsMax;
        cooldownRestant = 0;
    }

    public String getNom() {
        return nom;
    }

    public String getDescription() {
        return description;
    }

    public int getPuissance() {
        return puissance;
    }

    public int getCout() {
        return cout;
    }

    /** @return mana consommé lors d'une utilisation réussie */
    public int getCoutMana() {
        return coutMana;
    }

    public TypeRessource getTypeRessource() {
        return typeRessource;
    }

    /** @return {@code true} pour une compétence de soin */
    public boolean estSoin() {
        return typeCompetence == TypeCompetence.SOIN;
    }

    public TypeCompetence getTypeCompetence() {
        return typeCompetence;
    }

    public int getUtilisationsMax() {
        return utilisationsMax;
    }

    public int getUtilisationsRestantes() {
        return utilisationsRestantes;
    }

    /** @return durée totale du cooldown, en tours du possesseur */
    public int getCooldownTours() {
        return cooldownTours;
    }

    /** @return tours de cooldown restants */
    public int getCooldownRestant() {
        return cooldownRestant;
    }

    @Override
    public String toString() {
        return nom + " [puissance " + puissance + ", cout " + cout + " " + typeRessource
                + ", mana " + coutMana + ", cooldown " + cooldownRestant + "/" + cooldownTours
                + ", " + typeCompetence + ", usages " + utilisationsRestantes + "/" + utilisationsMax + "]";
    }
}
