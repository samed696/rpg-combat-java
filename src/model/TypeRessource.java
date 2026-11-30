package model;

/**
 * Ressource nécessaire pour utiliser une compétence.
 *
 * <p>Cette enum permet d'éviter les chaînes de caractères magiques
 * et rend explicite la règle "une compétence spéciale respecte sa ressource".</p>
 */
public enum TypeRessource {
    MANA,
    ENDURANCE,
    FOI
}
