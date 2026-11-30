package model;

/**
 * Niveau de difficulté de l'adversaire contrôlé par l'IA.
 *
 * <p>Cette valeur est une donnée de jeu : elle est choisie par le joueur dans
 * la console ou dans le menu graphique, puis transmise à la fabrique de
 * stratégies. Le moteur {@code Combat} ne connaît pas cette énumération : il
 * reçoit toujours un simple {@code SelecteurAction}.</p>
 */
public enum DifficulteIA {

    FACILE("Facile"),
    NORMAL("Normal"),
    DIFFICILE("Difficile");

    private final String libelle;

    DifficulteIA(String libelle) {
        this.libelle = libelle;
    }

    /** @return libellé affichable dans la console et dans l'interface graphique */
    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
