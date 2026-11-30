package test;

import combat.ResultatCombat;

import gui.CombatPanel;
import gui.ControleurCombat;
import gui.GameState;
import gui.MainFrame;
import gui.NouvellePartiePanel;

import interfaces.SelecteurAction;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import model.ActionCombat;
import model.Archer;
import model.Competence;
import model.Guerrier;
import model.Mage;
import model.Personnage;

import service.HistoriqueCombat;

import util.Hasard;

/**
 * Tests de l'intégration de l'historique des combats dans l'interface graphique.
 *
 * <p>Couvre : enregistrement d'une victoire et d'une défaite, absence de
 * doublon après rafraîchissement, conservation de plusieurs combats successifs
 * et persistance de l'historique lors d'un retour au menu.</p>
 *
 * <p>Dans Eclipse : Run As > Java Application.</p>
 */
public final class TestsHistoriqueGui {

    private static int verifications = 0;

    private TestsHistoriqueGui() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS HISTORIQUE GUI ===");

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
            System.out.println("ECHEC DES TESTS HISTORIQUE GUI : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications
                + " VERIFICATIONS HISTORIQUE GUI REUSSIES ===");
        System.out.println("TOUS LES TESTS HISTORIQUE GUI PASSENT");
    }

    private static void executer() {
        testVictoireEnregistree();
        testDefaiteEnregistree();
        testAucunDoublon();
        testCombatsSuccessifs();
        testRetourMenuConserveHistorique();
    }

    /** Une victoire GUI est ajoutée à l'historique et met le palmarès à jour. */
    private static void testVictoireEnregistree() {
        GameState etat = new GameState();
        Personnage heros = new Mage("Merlin");
        etat.setPersonnage(heros);

        Guerrier faible = new Guerrier("Faible");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        ControleurCombat controleur = new ControleurCombat(etat, faible,
                selection(ActionCombat.DEFENDRE), new Hasard(5), null);

        verifier(etat.getHistorique().getCombats().isEmpty(),
                "aucun combat enregistre avant la fin");
        controleur.jouer(ActionCombat.ATTAQUER);

        List<ResultatCombat> combats = etat.getHistorique().getCombats();
        verifier(combats.size() == 1, "victoire GUI enregistree une fois");
        ResultatCombat resultat = combats.get(0);
        verifier(resultat == controleur.getCombat().getResultat(),
                "resultat enregistre identique a celui du moteur");
        verifier(resultat.getVainqueur() == heros, "vainqueur est le joueur GUI");
        verifier(resultat.getPerdant() == faible, "perdant est l'adversaire");
        verifier(resultat.getNombreTours() == 1, "nombre de tours conserve");
        verifier(resultat.getResume().contains("Merlin")
                        && resultat.getResume().contains("Faible"),
                "resume du resultat reutilise");
        verifier(etat.getHistorique().getResume().contains("Merlin"),
                "resume de l'historique reutilise");
        verifier(etat.getJoueur().getVictoires() == 1
                        && etat.getJoueur().getDefaites() == 0,
                "palmares du joueur mis a jour en victoire");
    }

    /** Une défaite GUI est ajoutée à l'historique avec le bon vainqueur. */
    private static void testDefaiteEnregistree() {
        GameState etat = new GameState();
        Guerrier fragile = new Guerrier("Fragile");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etat.setPersonnage(fragile);

        Archer vainqueur = new Archer("Vainqueur");
        ControleurCombat controleur = new ControleurCombat(etat, vainqueur,
                selection(ActionCombat.ATTAQUER), new Hasard(7), null);
        controleur.jouer(ActionCombat.DEFENDRE);

        List<ResultatCombat> combats = etat.getHistorique().getCombats();
        verifier(combats.size() == 1, "defaite GUI enregistree une fois");
        ResultatCombat resultat = combats.get(0);
        verifier(resultat.getVainqueur() == vainqueur, "vainqueur est l'adversaire IA");
        verifier(resultat.getPerdant() == fragile, "perdant est le joueur GUI");
        verifier(resultat.getResume().contains("Vainqueur")
                        && resultat.getResume().contains("Fragile"),
                "resume de defaite reutilise");
        verifier(etat.getJoueur().getDefaites() == 1
                        && etat.getJoueur().getVictoires() == 0,
                "palmares du joueur mis a jour en defaite");
    }

    /** Les appels après la fin du combat et les rafraîchissements n'ajoutent rien. */
    private static void testAucunDoublon() {
        GameState etat = new GameState();
        Personnage heros = new Guerrier("Heros");
        etat.setPersonnage(heros);

        Guerrier faible = new Guerrier("Cible");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        ControleurCombat controleur = new ControleurCombat(etat, faible,
                selection(ActionCombat.DEFENDRE), new Hasard(11), null);
        controleur.jouer(ActionCombat.ATTAQUER);
        verifier(etat.getHistorique().getCombats().size() == 1,
                "premier combat enregistre");

        controleur.jouer(ActionCombat.ATTAQUER);
        controleur.jouer(ActionCombat.DEFENDRE);
        verifier(etat.getHistorique().getCombats().size() == 1,
                "actions supplementaires apres la fin sans nouvel enregistrement");

        CombatPanel vue = new CombatPanel(controleur);
        controleur.setObservateur(vue);
        controleur.setObservateur(null);
        controleur.setObservateur(vue);
        verifier(vue.getResultat().startsWith("Victoire"), "vue rafraichie avec le resultat");
        verifier(etat.getHistorique().getCombats().size() == 1,
                "rafraichissements de la vue sans doublon");
    }

    /** Deux combats successifs partagent le même historique et le même joueur. */
    private static void testCombatsSuccessifs() {
        GameState etat = new GameState();
        Personnage premierHeros = new Mage("Merlin");
        etat.setPersonnage(premierHeros);

        Guerrier premierAdversaire = new Guerrier("Garde");
        premierAdversaire.subirDegats(premierAdversaire.getPointsVieMax() - 1, true);
        ControleurCombat premierCombat = new ControleurCombat(etat, premierAdversaire,
                selection(ActionCombat.DEFENDRE), new Hasard(13), null);
        premierCombat.jouer(ActionCombat.ATTAQUER);

        Personnage secondHeros = new Archer("Robin");
        etat.setPersonnage(secondHeros);
        verifier(etat.getJoueur().getPersonnage() == secondHeros,
                "nouveau personnage rattache au joueur existant");

        Guerrier secondAdversaire = new Guerrier("Sentinelle");
        secondAdversaire.subirDegats(secondAdversaire.getPointsVieMax() - 1, true);
        ControleurCombat secondCombat = new ControleurCombat(etat, secondAdversaire,
                selection(ActionCombat.DEFENDRE), new Hasard(17), null);
        secondCombat.jouer(ActionCombat.ATTAQUER);

        List<ResultatCombat> combats = etat.getHistorique().getCombats();
        verifier(combats.size() == 2, "deux combats successifs conserves");
        verifier(combats.get(0).getVainqueur() == premierHeros,
                "premier combat intact dans l'historique");
        verifier(combats.get(1).getVainqueur() == secondHeros,
                "second combat ajoute apres le premier");
        verifier(etat.getHistorique().getResume().contains("Merlin")
                        && etat.getHistorique().getResume().contains("Robin"),
                "resume global contient les deux combats");
        verifier(etat.getJoueur().getVictoires() == 2,
                "palmares cumule les deux victoires");
    }

    /** Le retour au menu et la réouverture du combat ne vident pas l'historique. */
    private static void testRetourMenuConserveHistorique() {
        MainFrame frame = new MainFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1160, 740);
        frame.setHasardCombat(new Hasard(23));
        frame.setVisible(true);
        try {
            creerPersonnage(frame, "samed", 0);
            ControleurCombat controleur = frame.getControleurCombat();
            Personnage adversaire = controleur.getAdversaire();
            adversaire.subirDegats(adversaire.getPointsVieMax() - 1, true);
            controleur.jouer(ActionCombat.ATTAQUER);

            HistoriqueCombat historique = frame.getGameState().getHistorique();
            verifier(historique.getCombats().size() == 1,
                    "combat termine via la fenetre enregistre");

            frame.afficherMenu();
            verifier(frame.getGameState().getHistorique() == historique,
                    "instance d'historique unique apres retour menu");
            verifier(historique.getCombats().size() == 1,
                    "retour au menu ne supprime pas le combat");

            frame.afficherCombat();
            verifier(frame.getControleurCombat() != controleur,
                    "nouveau combat cree apres un combat termine");
            verifier(historique.getCombats().size() == 1,
                    "nouveau combat non termine non enregistre");
        } finally {
            frame.dispose();
        }
    }

    private static void creerPersonnage(MainFrame frame, String nom, int indexClasse) {
        bouton(frame, "Nouvelle partie").doClick();
        NouvellePartiePanel vue = frame.getNouvellePartiePanel();
        trouver(vue, JTextField.class).get(0).setText(nom);
        trouver(vue, JToggleButton.class).get(indexClasse).doClick();
        bouton(vue, "Valider la creation").doClick();
    }

    private static final class ActionFixe implements SelecteurAction {
        private final ActionCombat action;

        ActionFixe(ActionCombat action) {
            this.action = action;
        }

        @Override
        public ActionCombat choisirAction(Personnage acteur) {
            return action;
        }

        @Override
        public Competence choisirCompetence(Personnage acteur) {
            return null;
        }
    }

    private static SelecteurAction selection(ActionCombat action) {
        return new ActionFixe(action);
    }

    private static JButton bouton(Container parent, String texte) {
        for (JButton b : trouver(parent, JButton.class)) {
            if (texte.equals(b.getText())) {
                return b;
            }
        }
        throw new AssertionError("Bouton introuvable : " + texte);
    }

    private static <T> List<T> trouver(Container parent, Class<T> type) {
        List<T> resultat = new ArrayList<T>();
        collecter(parent, type, resultat);
        return resultat;
    }

    private static <T> void collecter(Component c, Class<T> type, List<T> resultat) {
        if (type.isInstance(c)) {
            resultat.add(type.cast(c));
        }
        if (c instanceof Container) {
            for (Component enfant : ((Container) c).getComponents()) {
                collecter(enfant, type, resultat);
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
