package model;

/**
 * Rôle d'une compétence dans le combat.
 *
 * <p>Cette distinction permet de séparer les sorts de soin classiques de
 * l'action {@code SOIGNER}. La compétence signature d'une classe est toujours
 * proposée via {@code COMPETENCE_SPECIALE}, même quand il s'agit du soin
 * sacré du Paladin.</p>
 */
public enum TypeCompetence {

    /** Compétence infligeant des dégâts. */
    ATTAQUE,

    /** Compétence rendant des points de vie. */
    SOIN
}
