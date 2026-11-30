package test;

import gui.ControleurCombat;
import gui.GameState;
import gui.HistoriquePanel;
import gui.MainFrame;
import gui.NouvellePartiePanel;
import gui.StatistiquesPanel;

import interfaces.SelecteurAction;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

import model.ActionCombat;
import model.Competence;
import model.DifficulteIA;
import model.Guerrier;
import model.Mage;
import model.Personnage;

import service.SelecteurActionStrategique;

import util.Hasard;

/** Tests de non-régression des écrans dérivés, des armes visuelles et du combat IA. */
public final class TestsPhase83 {

    private static int verifications = 0;

    private TestsPhase83() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS PHASE 8.3 ===");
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
            System.out.println("ECHEC DES TESTS PHASE 8.3 : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications + " VERIFICATIONS PHASE 8.3 REUSSIES ===");
        System.out.println("TOUS LES TESTS PHASE 8.3 PASSENT");
    }

    private static void executer() {
        testMenuPrincipal();
        testDifficultes();
        testCartesArmes();
        testCreationContreIA();
        testStatsEtHistorique();
    }

    private static void testMenuPrincipal() {
        MainFrame frame = new MainFrame();
        List<AbstractButton> boutons = trouver(frame, AbstractButton.class);
        verifier(boutonParTexte(boutons, "Nouvelle partie") != null,
                "bouton Nouvelle partie present");
        verifier(boutonParTexte(boutons, "Statistiques") != null,
                "bouton Statistiques present");
        verifier(boutonParTexte(boutons, "Historique") != null,
                "bouton Historique present");
        verifier(boutonParTexte(boutons, "Quitter") != null,
                "bouton Quitter present");
        verifier(boutonParTexte(boutons, "Joueur vs IA") == null,
                "aucun bouton Joueur vs IA");
        verifier(boutonParTexte(boutons, "Joueur vs Joueur") == null,
                "aucun bouton Joueur vs Joueur");
        List<JComboBox> listes = trouverComposants(frame, JComboBox.class);
        verifier(!listes.isEmpty() && listes.get(0).getItemCount() == 3,
                "trois difficultes proposees dans le menu");
        frame.dispose();
    }

    private static void testDifficultes() {
        GameState etat = new GameState();
        verifier(etat.getDifficulteIA() == DifficulteIA.NORMAL, "difficulte par defaut Normale");
        for (DifficulteIA difficulte : DifficulteIA.values()) {
            etat.setDifficulteIA(difficulte);
            verifier(etat.getDifficulteIA() == difficulte,
                    "difficulte conserve : " + difficulte.getLibelle());
        }
        verifier("FACILE".equals(DifficulteIA.FACILE.getLibelle().toUpperCase()),
                "libelle FACILE expose");
    }

    private static void testCartesArmes() {
        NouvellePartiePanel vue = new NouvellePartiePanel();
        JButton[] cartes = vue.getCartesArmes();
        verifier(cartes.length == 5, "cinq cartes d'armes proposees");
        verifier(cartes[0].getText().contains("Attaque +3"),
                "arme de classe Guerrier affiche ses vrais bonus");
        verifier(cartes[0].getText().contains("Défense +1"),
                "bonus de defense reel affiche");
        cartes[1].doClick();
        verifier(vue.getControleur().getApercu().getArme().contains("Epee longue"),
                "clic sur carte Equipe l'arme reelle");
        cartes[3].doClick();
        verifier(vue.getControleur().getApercu().getArme().contains("Baton runique"),
                "carte Baton runique appliquee");
        verifier(cartes[3].getText().contains("Sélectionnée"),
                "indicateur de selection visible");
        cartes[4].doClick();
        verifier(vue.getControleur().getApercu().getArme().contains("Epee legende"),
                "arme personnalisee conservee");
        List<JComboBox> listes = trouverComposants(vue, JComboBox.class);
        verifier(listes.size() == 1 && !listes.get(0).isVisible(),
                "combobox source de verite conservee mais masquee");
    }

    private static void testCreationContreIA() {
        MainFrame frame = new MainFrame();
        frame.setDefaultCloseOperation(javax.swing.JFrame.DO_NOTHING_ON_CLOSE);
        frame.setHasardCombat(new Hasard(83));
        frame.setVisible(true);
        try {
            frame.doLayout();
            frame.validate();

            trouverComposants(frame, JComboBox.class).get(0)
                    .setSelectedItem(DifficulteIA.FACILE);
            bouton(frame, "Nouvelle partie").doClick();
            NouvellePartiePanel creation = frame.getNouvellePartiePanel();
            verifier(creation.isShowing(), "creation affichee par Nouvelle partie");

            trouverComposants(creation, javax.swing.JTextField.class).get(0).setText("Alice");
            trouver(creation, javax.swing.JToggleButton.class).get(1).doClick();
            creation.getCartesArmes()[1].doClick();
            bouton(creation, "Valider la creation").doClick();

            verifier("Alice".equals(frame.getPersonnageCree().getNom()),
                    "personnage cree avant le combat");
            verifier(frame.getCombatPanel() != null, "combat AI lance apres creation");
            verifier(frame.getCombatPanel().getNomAdversaire().startsWith("Adversaire "),
                    "adversaire issu de la fabrique");
            verifier(frame.getControleurCombat().getDifficulteIA() == DifficulteIA.FACILE,
                    "difficulte choisie appliquee au combat");
            verifier(frame.getControleurCombat().getSelecteurAdversaire()
                            instanceof SelecteurActionStrategique,
                    "adversaire pilote par l'IA strategique");
            verifier(frame.getStatut().getText().contains("Combat lancé"),
                    "combat annonce dans la barre de statut");
        } finally {
            frame.dispose();
        }
    }

    private static void testStatsEtHistorique() {
        GameState etat = new GameState();
        StatistiquesPanel stats = new StatistiquesPanel(etat);
        HistoriquePanel historique = new HistoriquePanel(etat);
        verifier("0".equals(stats.getCombats()), "aucun combat au depart");
        verifier("0".equals(stats.getVictoires()), "aucune victoire au depart");
        verifier("—".equals(stats.getTauxVictoire()), "taux non calculable quand vide");
        verifier(historique.getNombreCombatsAffiches() == 0, "historique vide");
        verifier(historique.getMessage().contains("Aucun combat"),
                "message clair quand historique vide");

        Personnage heros = new Mage("Merlin");
        etat.setPersonnage(heros);
        Personnage faible = new Guerrier("Cible");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        ControleurCombat combat = new ControleurCombat(etat, faible,
                new SelecteurAttaqueFixe(), new Hasard(5), null);
        combat.jouer(ActionCombat.ATTAQUER);
        stats.actualiser(etat);
        historique.actualiser(etat);
        verifier("1".equals(stats.getCombats()), "combat compte dans les statistiques");
        verifier("1".equals(stats.getVictoires()), "victoire comptabilisee");
        verifier(stats.getTauxVictoire().contains("100"), "taux calcule");
        verifier(historique.getNombreCombatsAffiches() == 1, "combat affiche dans historique");
        verifier(historique.getCombatAffiche(0).contains("Merlin"),
                "joueur present dans l'historique");
        verifier(historique.getCombatAffiche(0).contains("Vainqueur"),
                "resultat present dans l'historique");
        verifier(bouton(stats, "Retour au menu") != null, "bouton Retour statistiques");
        verifier(bouton(historique, "Retour au menu") != null, "bouton Retour historique");
    }

    /** Sélecteur de test déterministe pour la réponse de l'adversaire IA simulé. */
    private static final class SelecteurAttaqueFixe implements SelecteurAction {
        @Override
        public ActionCombat choisirAction(Personnage acteur) {
            return ActionCombat.ATTAQUER;
        }

        @Override
        public Competence choisirCompetence(Personnage acteur) {
            return null;
        }
    }

    private static List<AbstractButton> trouver(Container parent, Class<?> type) {
        List<AbstractButton> resultats = new ArrayList<AbstractButton>();
        for (Component composant : parent.getComponents()) {
            if (type.isInstance(composant)) {
                resultats.add((AbstractButton) composant);
            }
            if (composant instanceof Container) {
                resultats.addAll(trouver((Container) composant, type));
            }
        }
        return resultats;
    }

    private static <T extends Component> List<T> trouverComposants(Container parent, Class<T> type) {
        List<T> resultats = new ArrayList<T>();
        for (Component composant : parent.getComponents()) {
            if (type.isInstance(composant)) {
                resultats.add(type.cast(composant));
            }
            if (composant instanceof Container) {
                resultats.addAll(trouverComposants((Container) composant, type));
            }
        }
        return resultats;
    }

    private static AbstractButton boutonParTexte(List<AbstractButton> boutons, String texte) {
        for (AbstractButton bouton : boutons) {
            if (bouton.getText() != null && bouton.getText().contains(texte)) {
                return bouton;
            }
        }
        return null;
    }

    private static JButton bouton(Container parent, String texte) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JButton && texte.equals(((JButton) composant).getText())) {
                return (JButton) composant;
            }
            if (composant instanceof Container) {
                JButton trouve = bouton((Container) composant, texte);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private static void verifier(boolean condition, String message) {
        verifications++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
