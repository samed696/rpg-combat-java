package test;

import gui.ControleurCombat;
import gui.GameState;
import gui.MainFrame;
import gui.NouvellePartiePanel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import interfaces.Magique;
import model.DifficulteIA;
import model.Personnage;

/**
 * Tests permanents de l'écran de création Swing, sans JUnit.
 *
 * <p>Ils vérifient surtout la correction apportée au bouton « Valider » :
 * le personnage est enregistré dans {@link GameState}, la création enchaîne
 * directement sur l'écran de combat et aucun retour automatique au menu ne se
 * produit. Une validation invalide doit laisser l'état inchangé.</p>
 *
 * <p>Dans Eclipse : Run As > Java Application.</p>
 */
public final class TestsGuiCreation {

    private static int verifications = 0;

    private TestsGuiCreation() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS GUI - CREATION DE PERSONNAGE ===");

        final String[] erreur = {null};
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                try {
                    executer();
                } catch (Throwable e) {
                    erreur[0] = e.getClass().getSimpleName() + " : " + e.getMessage();
                    e.printStackTrace();
                }
            }
        });

        if (erreur[0] != null) {
            System.out.println("ECHEC DES TESTS GUI : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications + " VERIFICATIONS GUI REUSSIES ===");
        System.out.println("TOUS LES TESTS GUI PASSENT");
    }

    private static void executer() {
        MainFrame frame = new MainFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1160, 740);
        frame.setVisible(true);
        try {
            frame.doLayout();
            frame.validate();

            GameState etat = frame.getGameState();
            verifier(!etat.aPersonnage(), "aucun personnage au depart");
            verifier(!frame.preparerNavigationCombat(), "combat refuse sans personnage");
            verifier(frame.getStatut().getText().contains("Créez d'abord"),
                    "message d'attente avant creation");

            List<JComboBox> listesMenu = trouver(frame, JComboBox.class);
            verifier(!listesMenu.isEmpty(), "menu propose le choix de difficulte IA");
            verifier(DifficulteIA.NORMAL.equals(listesMenu.get(0).getSelectedItem()),
                    "difficulte IA initiale Normale");
            listesMenu.get(0).setSelectedItem(DifficulteIA.DIFFICILE);
            verifier(etat.getDifficulteIA() == DifficulteIA.DIFFICILE,
                    "le menu met a jour la difficulte dans GameState");

            bouton(frame, "Nouvelle partie").doClick();
            NouvellePartiePanel vue = frame.getNouvellePartiePanel();
            verifier(vue.isShowing(), "ecran de creation affiche");
            verifier(!frame.getMenuPanel().isShowing(), "menu masque pendant la creation");

            List<JTextField> champs = trouver(vue, JTextField.class);
            verifier(champs.size() >= 1, "champ de nom present");
            champs.get(0).setText("  Alice  ");

            List<JToggleButton> classes = trouver(vue, JToggleButton.class);
            verifier(classes.size() == 4, "quatre classes proposees");
            classes.get(1).doClick();
            verifier("Mage".equals(vue.getControleur().getApercu().getClasse()),
                    "classe Mage selectionnee dans l'apercu");

            List<JComboBox> listes = trouver(vue, JComboBox.class);
            verifier(listes.size() == 1, "liste d'armes unique");
            listes.get(0).setSelectedIndex(3);
            verifier(vue.getControleur().getApercu().getArme().contains("Baton runique"),
                    "arme compatible selectionnee dans l'apercu");

            JButton valider = bouton(vue, "Valider la creation");
            verifier(valider != null, "bouton Valider present");
            verifier(bouton(vue, "Retour au menu") != null, "bouton Retour present");

            valider.doClick();

            verifier(etat.aPersonnage(), "personnage conserve dans GameState");
            Personnage cree = etat.getPersonnage();
            verifier(cree != null, "personnage cree non nul");
            verifier(cree == frame.getPersonnageCree(), "acces principal au meme personnage");
            verifier("Alice".equals(cree.getNom()), "nom nettoye par Validateurs");
            verifier("Mage".equals(cree.getClasse()), "classe reelle creee par la fabrique");
            verifier(cree instanceof Magique, "type concret Mage issu de la fabrique");
            verifier("Baton runique".equals(cree.getArme().getNom()),
                    "arme reelle equipe sur le personnage");
            Magique magique = (Magique) cree;
            verifier(magique.getMana() == magique.getManaMax() && magique.getManaMax() > 0,
                    "ressource magique reelle conservee");
            verifier(cree.getPointsVie() == cree.getPointsVieMax(), "points de vie reels");

            verifier(!vue.isShowing(), "creation quittee apres validation");
            verifier(!frame.getMenuPanel().isShowing(), "aucun retour au menu apres validation");
            verifier(frame.getCombatPanel() != null, "ecran de combat cree");
            verifier(frame.getCombatPanel().isShowing(), "ecran de combat affiche apres validation");
            verifier(frame.getControleurCombat() != null, "controleur de combat cree");
            verifier(frame.getControleurCombat().getJoueur() == cree,
                    "combat alimente par le personnage de GameState");
            verifier(frame.getControleurCombat().getDifficulteIA() == DifficulteIA.DIFFICILE,
                    "le combat GUI utilise la difficulte choisie dans le menu");
            verifier(frame.getControleurCombat().getSelecteurAdversaire() instanceof service.SelecteurActionStrategique,
                    "l'adversaire GUI utilise le selecteur strategique");
            verifier("Alice".equals(frame.getCombatPanel().getNomJoueur()),
                    "nom du joueur affiche dans le combat");
            verifier("Mage".equals(frame.getCombatPanel().getClasseJoueur()),
                    "classe du joueur affichee dans le combat");
            verifier(frame.getCombatPanel().getRessourceJoueur().contains("Mana"),
                    "ressource reelle affichee dans le combat");
            verifier(frame.getCombatPanel().getNomAdversaire().startsWith("Adversaire "),
                    "adversaire cree par la fabrique et affiche");
            verifier(frame.getCombatPanel().isPortraitPresent(), "portraits locaux charges");

            verifier(vue.getMessage().contains("conserv"), "confirmation conservee dans la vue");
            verifier(vue.getMessage().contains("Alice"), "nom conserve dans la confirmation");
            verifier(vue.getMessage().contains("Baton runique"),
                    "arme conservee dans la confirmation");
            verifier(frame.getStatut().getText().contains("Combat lancé"),
                    "combat annonce dans la barre de statut");

            verifier(frame.preparerNavigationCombat(), "navigation combat preparee");
            verifier(frame.getStatut().getText().contains("Combat prêt"),
                    "statut de preparation au combat");

            frame.afficherCreation();
            verifier(vue.isShowing(), "retour explicite a la creation pour une nouvelle validation");
            champs.get(0).setText("");
            valider.doClick();
            verifier(vue.getMessage().startsWith("Erreur"), "erreur de validation affichee");
            verifier(vue.isShowing(), "validation invalide : on reste sur la creation");
            verifier(!frame.getMenuPanel().isShowing(),
                    "validation invalide : aucun retour au menu");
            verifier(etat.getPersonnage() == cree,
                    "validation invalide : personnage conserve intact");
            verifier("Alice".equals(etat.getPersonnage().getNom()),
                    "validation invalide : nom conserve intact");

            bouton(vue, "Retour au menu").doClick();
            verifier(!vue.isShowing(), "Retour explicite quitte la creation");
            verifier(frame.getMenuPanel().isShowing(), "Retour explicite affiche le menu");
            verifier(etat.getPersonnage() == cree,
                    "etat partage conserve apres un retour explicite");
        } finally {
            frame.dispose();
        }
    }

    private static JButton bouton(Container parent, String texte) {
        List<JButton> boutons = trouver(parent, JButton.class);
        for (JButton bouton : boutons) {
            if (texte.equals(bouton.getText())) {
                return bouton;
            }
        }
        return null;
    }

    private static <T> List<T> trouver(Container parent, Class<T> type) {
        List<T> resultat = new ArrayList<T>();
        collecter(parent, type, resultat);
        return resultat;
    }

    private static <T> void collecter(Component composant, Class<T> type, List<T> resultat) {
        if (type.isInstance(composant)) {
            resultat.add(type.cast(composant));
        }
        if (composant instanceof Container) {
            Component[] enfants = ((Container) composant).getComponents();
            for (int i = 0; i < enfants.length; i++) {
                collecter(enfants[i], type, resultat);
            }
        }
    }

    private static void verifier(boolean condition, String message) {
        verifications++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
