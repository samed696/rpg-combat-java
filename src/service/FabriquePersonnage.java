package service;

import model.Archer;
import model.Guerrier;
import model.Mage;
import model.Paladin;
import model.Personnage;
import model.TypePersonnage;
import util.Hasard;

/**
 * Fabrique de personnages.
 *
 * <p>C'est le seul endroit du projet qui connaît les classes concrètes.
 * La console et le moteur de combat manipulent uniquement {@link Personnage},
 * ce qui rend l'ajout d'une nouvelle classe de personnage beaucoup plus simple.</p>
 */
public final class FabriquePersonnage {

    private FabriquePersonnage() {
        throw new AssertionError("Classe utilitaire : instanciation interdite.");
    }

    /**
     * Crée un personnage à partir du type choisi.
     *
     * @param type type de personnage
     * @param nom  nom du personnage
     * @return instance concrète de {@link Personnage}
     */
    public static Personnage creer(TypePersonnage type, String nom) {
        if (type == null) {
            throw new IllegalArgumentException("Le type de personnage est obligatoire.");
        }
        switch (type) {
            case GUERRIER:
                return new Guerrier(nom);
            case MAGE:
                return new Mage(nom);
            case ARCHER:
                return new Archer(nom);
            case PALADIN:
                return new Paladin(nom);
            default:
                throw new IllegalArgumentException("Type de personnage non pris en charge : " + type);
        }
    }

    /**
     * Crée un adversaire aléatoire pour le mode Joueur contre IA.
     *
     * @param hasard générateur aléatoire injecté
     * @return adversaire concret
     */
    public static Personnage creerAdversaireAleatoire(Hasard hasard) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        TypePersonnage[] types = TypePersonnage.values();
        TypePersonnage type = types[hasard.entre(0, types.length - 1)];
        return creer(type, "Adversaire " + type.name());
    }
}
