package util;

import java.util.InputMismatchException;
import java.util.Scanner;

/**
 * Lecture clavier sécurisée pour le mode console.
 *
 * <p>Un seul {@link Scanner} est conservé pour toute l'application :
 * le fermer fermerait {@code System.in} et rendrait la suite du programme inutilisable.</p>
 */
public class Clavier {

    private final Scanner scanner;

    public Clavier() {
        this.scanner = new Scanner(System.in);
    }

    /**
     * Lit une ligne de texte.
     *
     * @param message invite affichée à l'utilisateur
     * @return texte saisi
     */
    public String lireTexte(String message) {
        System.out.print(message);
        return scanner.nextLine();
    }

    /**
     * Lit un entier dans un intervalle et boucle jusqu'à une saisie valide.
     *
     * @param message invite affichée
     * @param min     borne inférieure incluse
     * @param max     borne supérieure incluse
     * @return entier valide
     */
    public int lireEntier(String message, int min, int max) {
        while (true) {
            System.out.print(message);
            try {
                int valeur = scanner.nextInt();
                scanner.nextLine(); // consomme la fin de ligne restante
                return Validateurs.entierEntre(valeur, min, max);
            } catch (InputMismatchException e) {
                System.out.println("Erreur : veuillez saisir un nombre entier.");
                scanner.nextLine(); // vide la saisie incorrecte
            } catch (IllegalArgumentException e) {
                System.out.println("Erreur : " + e.getMessage());
            }
        }
    }

    /**
     * Lit un entier strictement positif.
     *
     * @param message invite affichée
     * @return entier positif
     */
    public int lireEntierPositif(String message) {
        return lireEntier(message, 1, Integer.MAX_VALUE);
    }
}
