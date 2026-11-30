package interfaces;

import model.Personnage;

/**
 * Contrat pour les personnages capables de soigner.
 *
 * <p>Deux classes concrètes implémentent cette interface :
 * {@code Mage} utilise le mana, {@code Paladin} utilise la foi.
 * C'est un exemple concret de polymorphisme : la console et le combat
 * manipulent une référence {@code Soignable} sans connaître la classe réelle.</p>
 */
public interface Soignable {

    /**
     * Vérifie si le soin est possible : cible vivante, blessée et ressources suffisantes.
     *
     * @param cible personnage à soigner
     * @return {@code true} si le soin peut être réalisé
     */
    boolean peutSoigner(Personnage cible);

    /**
     * Soigne la cible dans la limite de ses points de vie maximum.
     *
     * @param cible personnage à soigner
     * @return nombre de points de vie réellement rendus
     */
    int soigner(Personnage cible);
}
