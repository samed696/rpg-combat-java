package main;

import combat.Combat;
import combat.ResultatCombat;

import model.Arme;
import model.DifficulteIA;
import model.Joueur;
import model.Personnage;
import model.TypePersonnage;

import service.FabriqueIA;
import service.FabriquePersonnage;
import service.HistoriqueCombat;
import service.SelecteurActionStrategique;

import util.Clavier;
import util.Hasard;
import util.Validateurs;

/**
 * Point d'entrée console du Jeu de Combat RPG.
 *
 * <p>Cette classe gère uniquement les menus, les saisies et l'affichage.
 * Elle ne contient aucune règle de combat : elle délègue tout au moteur
 * {@link Combat} et affiche le {@link ResultatCombat} retourné.</p>
 */
public class JeuRpgConsole {

    private static final int BONUS_ARME_MAX = 200;

    private final Clavier clavier;
    private Joueur joueur;
    private final HistoriqueCombat historique;
    private final Hasard hasard;
    private DifficulteIA difficulteIA = DifficulteIA.NORMAL;

    /** Constructeur utilisé par le jeu : aléatoire réel. */
    public JeuRpgConsole() {
        this(new Hasard());
    }

    /**
     * Constructeur avec générateur injecté, utilisé par les tests de menu
     * pour obtenir des adversaires déterministes.
     *
     * @param hasard générateur aléatoire
     */
    public JeuRpgConsole(Hasard hasard) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        this.clavier = new Clavier();
        this.historique = new HistoriqueCombat();
        this.hasard = hasard;
        this.joueur = null;
    }

    public static void main(String[] args) {
        new JeuRpgConsole().demarrer();
    }

    /** Lance la boucle principale de l'application. */
    public void demarrer() {
        System.out.println("==========================================");
        System.out.println("   JEU DE COMBAT RPG - VERSION CONSOLE");
        System.out.println("==========================================");
        demanderPseudo();

        while (true) {
            afficherMenu();
            int choix = clavier.lireEntier("Votre choix : ", 1, 8);
            if (choix == 7) {
                System.out.println("Merci d'avoir joue. Au revoir, " + joueur.getPseudo() + " !");
                return;
            }
            traiterChoix(choix);
        }
    }

    private void demanderPseudo() {
        if (joueur == null) {
            String pseudo = lireNom("Choisissez votre pseudo : ");
            joueur = new Joueur(pseudo);
        }
    }

    private void afficherMenu() {
        System.out.println();
        System.out.println("----- MENU PRINCIPAL -----");
        System.out.println("Joueur : " + joueur);
        System.out.println("1. Creer ou recreer un personnage");
        System.out.println("2. Voir les statistiques");
        System.out.println("3. Equiper / changer d'arme");
        System.out.println("4. Combattre contre l'IA");
        System.out.println("5. Combattre contre un second joueur local");
        System.out.println("6. Voir l'historique des combats");
        System.out.println("7. Quitter");
        System.out.println("8. Difficulte de l'IA : " + difficulteIA.getLibelle());
    }

    private void traiterChoix(int choix) {
        switch (choix) {
            case 1:
                creerPersonnage();
                break;
            case 2:
                voirStatistiques();
                break;
            case 3:
                if (joueur != null && joueur.getPersonnage() != null) {
                    equiperArmeChoisie(joueur.getPersonnage());
                } else {
                    System.out.println("Creez d'abord un personnage.");
                }
                break;
            case 4:
                lancerCombat(true);
                break;
            case 5:
                lancerCombat(false);
                break;
            case 6:
                voirHistorique();
                break;
            case 8:
                configurerDifficulteIA();
                break;
            default:
                System.out.println("Choix non pris en charge.");
                break;
        }
    }

    private void creerPersonnage() {
        String nom = lireNom("Nom du personnage : ");
        TypePersonnage type = demanderType("Types disponibles :");
        Personnage personnage = FabriquePersonnage.creer(type, nom);
        equiperArmeChoisie(personnage);
        joueur.definirPersonnage(personnage);
        System.out.println("Personnage cree : " + personnage);
        voirStatistiques();
    }

    /**
     * Crée le second personnage pour le mode "joueur contre joueur".
     * Il n'est pas attribué au joueur principal.
     */
    private Personnage creerPersonnageInvite() {
        System.out.println();
        System.out.println("--- Creation du second personnage ---");
        String nom = lireNom("Nom du second personnage : ");
        TypePersonnage type = demanderType("Types disponibles pour le second joueur :");
        Personnage personnage = FabriquePersonnage.creer(type, nom);
        equiperArmeChoisie(personnage);
        System.out.println("Second personnage cree : " + personnage);
        return personnage;
    }

    private TypePersonnage demanderType(String titre) {
        System.out.println(titre);
        TypePersonnage[] types = TypePersonnage.values();
        for (int i = 0; i < types.length; i++) {
            System.out.println("  " + (i + 1) + ". " + types[i].name());
        }
        int choix = clavier.lireEntier("Type de personnage : ", 1, types.length);
        return types[choix - 1];
    }

    /** Demande à l'utilisateur le niveau de difficulté de l'adversaire IA. */
    private void configurerDifficulteIA() {
        System.out.println("----- DIFFICULTE DE L'IA -----");
        DifficulteIA[] difficultes = DifficulteIA.values();
        for (int i = 0; i < difficultes.length; i++) {
            System.out.println("  " + (i + 1) + ". " + difficultes[i].getLibelle());
        }
        int choix = clavier.lireEntier("Difficulte de l'IA : ", 1, difficultes.length);
        definirDifficulteIA(difficultes[choix - 1]);
    }

    /** @return difficulté actuellement configurée pour l'IA */
    public DifficulteIA getDifficulteIA() {
        return difficulteIA;
    }

    /**
     * Configure la difficulté utilisée au prochain combat contre l'IA.
     *
     * @param difficulte nouvelle difficulté, non {@code null}
     */
    public void definirDifficulteIA(DifficulteIA difficulte) {
        if (difficulte == null) {
            throw new IllegalArgumentException("La difficulte est obligatoire.");
        }
        this.difficulteIA = difficulte;
        System.out.println("Difficulte de l'IA : " + difficulteIA.getLibelle());
    }

    private void equiperArmeChoisie(Personnage personnage) {
        System.out.println("Armes disponibles :");
        System.out.println("  1. Conserver l'arme actuelle (" + personnage.getArme().getNom() + ")");
        System.out.println("  2. Epee longue (+5 attaque, +1 defense)");
        System.out.println("  3. Arc renforce (+4 attaque, +0 defense)");
        System.out.println("  4. Baton runique (+2 attaque, +3 defense)");
        System.out.println("  5. Arme personnalisee");

        int choix = clavier.lireEntier("Choix de l'arme : ", 1, 5);
        switch (choix) {
            case 1:
                System.out.println("Arme conservee : " + personnage.getArme());
                return;
            case 2:
                personnage.equiperArme(new Arme("Epee longue", 5, 1));
                break;
            case 3:
                personnage.equiperArme(new Arme("Arc renforce", 4, 0));
                break;
            case 4:
                personnage.equiperArme(new Arme("Baton runique", 2, 3));
                break;
            case 5:
                String nomArme = lireNom("Nom de l'arme personnalisee : ");
                int attaque = clavier.lireEntier("Bonus d'attaque (0 ou plus) : ", 0, BONUS_ARME_MAX);
                int defense = clavier.lireEntier("Bonus de defense (0 ou plus) : ", 0, BONUS_ARME_MAX);
                personnage.equiperArme(new Arme(nomArme, attaque, defense));
                break;
            default:
                throw new IllegalStateException("Choix d'arme non pris en charge : " + choix);
        }
        System.out.println("Arme equipee : " + personnage.getArme());
    }

    private void voirStatistiques() {
        if (joueur == null || joueur.getPersonnage() == null) {
            System.out.println("Aucun personnage cree pour le moment.");
            return;
        }
        System.out.println("----- STATISTIQUES -----");
        System.out.println(joueur.getPersonnage().getStatistiques());
        System.out.println(joueur);
    }

    private void lancerCombat(boolean contreIA) {
        if (joueur == null || joueur.getPersonnage() == null) {
            System.out.println("Creez d'abord un personnage avant de combattre.");
            return;
        }

        Personnage principal = joueur.getPersonnage();
        SelecteurActionConsole selecteurPrincipal = new SelecteurActionConsole(clavier);
        Combat combat;

        if (contreIA) {
            Personnage adversaire = FabriquePersonnage.creerAdversaireAleatoire(hasard);
            System.out.println("Un adversaire apparait : " + adversaire);
            System.out.println("Difficulte de l'IA : " + difficulteIA.getLibelle());
            SelecteurActionStrategique selecteurIA = FabriqueIA.creerSelecteur(
                    hasard, difficulteIA, principal);
            combat = new Combat(principal, adversaire, selecteurPrincipal, selecteurIA, hasard);
        } else {
            Personnage adversaire = creerPersonnageInvite();
            SelecteurActionConsole selecteurAdverse = new SelecteurActionConsole(clavier);
            combat = new Combat(principal, adversaire, selecteurPrincipal, selecteurAdverse, hasard);
        }

        ResultatCombat resultat = combat.demarrer();
        historique.ajouter(joueur, resultat);
        afficherResultat(resultat);
    }

    private void voirHistorique() {
        System.out.println("----- HISTORIQUE -----");
        System.out.println(historique.getResume());
        if (historique.getCombats().isEmpty()) {
            return;
        }
        int numero = clavier.lireEntier("Numero du combat a detailer (0 = retour) : ",
                0, historique.getCombats().size());
        if (numero > 0) {
            System.out.println(historique.getCombats().get(numero - 1).getResume());
        }
    }

    private void afficherResultat(ResultatCombat resultat) {
        System.out.println();
        System.out.println(resultat.getResume());
        System.out.println("Palmares apres combat : " + joueur);
    }

    private String lireNom(String message) {
        while (true) {
            try {
                return Validateurs.texteObligatoire(clavier.lireTexte(message));
            } catch (IllegalArgumentException e) {
                System.out.println("Erreur : " + e.getMessage());
            }
        }
    }
}
