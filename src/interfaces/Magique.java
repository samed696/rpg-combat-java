package interfaces;

import model.Competence;
import model.Personnage;

/**
 * Contrat pour les personnages utilisant du mana.
 *
 * <p>L'interface est implémentée par la classe abstraite {@code PersonnageMagique}.
 * {@code Mage} hérite donc de ce comportement sans avoir à le réécrire.</p>
 */
public interface Magique {

    /** @return mana actuel */
    int getMana();

    /** @return mana maximum */
    int getManaMax();

    /**
     * Vérifie qu'un sort peut être lancé (type MANA, ressources et usages restants).
     *
     * @param sort compétence magique à vérifier
     * @return {@code true} si le sort est lançable
     */
    boolean peutLancerSort(Competence sort);

    /**
     * Lance un sort sur une cible et consomme le mana nécessaire.
     *
     * @param sort  sort à lancer
     * @param cible cible du sort
     * @return dégâts infligés
     */
    int lancerSort(Competence sort, Personnage cible);
}
