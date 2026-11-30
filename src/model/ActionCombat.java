package model;

/**
 * Actions possibles pendant un tour de combat.
 *
 * <p>Aucune action "fuir" n'est prévue : le diagramme de cas d'utilisation
 * et le moteur de combat ne gèrent que ces quatre actions.</p>
 */
public enum ActionCombat {
    ATTAQUER,
    DEFENDRE,
    COMPETENCE_SPECIALE,
    SOIGNER
}
