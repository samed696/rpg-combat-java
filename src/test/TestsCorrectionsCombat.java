package test;

import gui.CombatPanel;
import gui.ControleurCombat;
import gui.GameState;
import gui.MainFrame;
import gui.NouvellePartiePanel;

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
import model.Guerrier;
import model.Mage;
import model.Paladin;
import model.Personnage;
import util.Hasard;

/**
 * Tests permanents des corrections apportées à l'écran de combat.
 *
 * <p>Couvre : le personnage créé reste exactement celui du combat (Paladin
 * "samed"), la numérotation des tours complets, la terminologie de résultat et
 * la lisibilité du journal sans sélection bleue.</p>
 *
 * <p>Dans Eclipse : Run As > Java Application.</p>
 */
public final class TestsCorrectionsCombat {

    private static int verifications = 0;

    private TestsCorrectionsCombat() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS CORRECTIONS COMBAT ===");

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
            System.out.println("ECHEC DES TESTS CORRECTIONS COMBAT : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications
                + " VERIFICATIONS CORRECTIONS COMBAT REUSSIES ===");
        System.out.println("TOUS LES TESTS CORRECTIONS COMBAT PASSENT");
    }

    private static void executer() {
        testIdentitePersonnageCree();
        testNumerotationTours();
        testResultats();
        testJournal();
    }

    /**
     * Reproduit le scénario exact : un Guerrier "samed" puis un Paladin
     * "samed". Le second combat doit utiliser le Paladin, pas l'ancien combat.
     */
    private static void testIdentitePersonnageCree() {
        MainFrame frame = new MainFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1160, 740);
        frame.setHasardCombat(new Hasard(23));
        frame.setVisible(true);
        try {
            creerPersonnage(frame, "samed", 0);
            verifier("Guerrier".equals(frame.getCombatPanel().getClasseJoueur()),
                    "premier personnage Guerrier affiche");

            frame.afficherMenu();
            creerPersonnage(frame, "samed", 3);

            Personnage paladin = frame.getGameState().getPersonnage();
            verifier("Paladin".equals(paladin.getClasse()),
                    "GameState contient le Paladin valide");
            verifier(paladin instanceof Paladin, "instance concrete Paladin conservee");
            verifier(paladin == frame.getControleurCombat().getJoueur(),
                    "le combat utilise l'instance exacte de GameState");
            verifier("samed".equals(paladin.getNom()), "nom du joueur conserve");

            CombatPanel vue = frame.getCombatPanel();
            verifier("Paladin".equals(vue.getClasseJoueur()),
                    "classe Paladin affichee dans le combat");
            verifier("samed".equals(vue.getNomJoueur()), "nom samed affiche");
            verifier(vue.getRessourceJoueur().contains("Foi"),
                    "ressource Foi du Paladin affichee");
            verifier(!vue.getRessourceJoueur().contains("Mana"),
                    "aucune ressource Mage pour un Paladin");
            verifier(vue.getBoutonCompetence().getToolTipText() != null,
                    "competence du Paladin presentee");
            verifier(vue.getBoutonSoigner().isVisible(), "Paladin peut se soigner");
            verifier(!vue.getBoutonSoigner().isEnabled(),
                    "soin desactive a PV pleins, conformement a la regle metier");

            int pvAttendus = paladin.getPointsVie();
            verifier(vue.getPointsVieJoueur().startsWith(String.valueOf(pvAttendus)),
                    "PV reels du Paladin affiches");
            verifier(vue.getJournal().contains("Guerrier") == false
                            || vue.getJournal().contains("Adversaire"),
                    "journal reconstruit pour le nouveau combat");

            // Un simple retour au menu ne doit pas recréer un combat identique.
            CombatPanel vueAvant = frame.getCombatPanel();
            frame.afficherMenu();
            frame.afficherCombat();
            verifier(frame.getCombatPanel() == vueAvant,
                    "combat conserve si aucun nouveau personnage n'est valide");
            verifier(frame.getControleurCombat().getJoueur() == paladin,
                    "toujours le meme Paladin après navigation simple");
        } finally {
            frame.dispose();
        }
    }

    /** Vérifie que Tour 1 puis Tour 2 sont affichés, jamais Tour 3. */
    private static void testNumerotationTours() {
        GameState etat = new GameState();
        Personnage heros = new Mage("Merlin");
        etat.setPersonnage(heros);
        ControleurCombat controleur = new ControleurCombat(etat, new Guerrier("Garde"),
                selection(ActionCombat.DEFENDRE), new Hasard(11), null);
        CombatPanel vue = new CombatPanel(controleur);

        verifier(vue.getJournal().contains("Tour 1 - a vous de jouer."),
                "journal initial annonce le tour 1");
        verifier(!vue.getJournal().contains("Tour 2"), "aucun tour 2 avant action");

        vue.getBoutonAttaquer().doClick();
        String journalUn = vue.getJournal();
        verifier(journalUn.contains("Tour 1 - Merlin"), "action joueur au tour 1");
        verifier(journalUn.contains("Tour 1 - Garde"), "reponse IA au meme tour 1");
        verifier(!journalUn.contains("Tour 2 -"), "pas de saut au tour 2");
        verifier(controleur.getCombat().getNombreTours() == 2,
                "moteur a bien deux actions pour un tour complet");

        vue.getBoutonDefendre().doClick();
        String journalDeux = vue.getJournal();
        verifier(journalDeux.contains("Tour 2 - Merlin"), "second tour affiche 2");
        verifier(journalDeux.contains("Tour 2 - Garde"), "reponse IA au tour 2");
        verifier(!journalDeux.contains("Tour 3"), "aucun tour 3 apres deux tours complets");
        verifier(controleur.getCombat().getNombreTours() == 4,
                "compteur interne moteur intact");
    }

    /** Vérifie les textes de victoire et de défaite, sans forme incorrecte. */
    private static void testResultats() {
        GameState etatVictoire = new GameState();
        Personnage heros = new Mage("Herros");
        etatVictoire.setPersonnage(heros);
        Guerrier faible = new Guerrier("Faible");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        ControleurCombat victoire = new ControleurCombat(etatVictoire, faible,
                selection(ActionCombat.DEFENDRE), new Hasard(5), null);
        CombatPanel vueVictoire = new CombatPanel(victoire);
        victoire.jouer(ActionCombat.ATTAQUER);

        verifier(vueVictoire.getResultat().startsWith("Victoire"),
                "victoire affichee avec une majuscule");
        verifier(vueVictoire.getMessage().equals("Victoire !"), "message final de victoire");
        verifier(vueVictoire.getJournal().contains("Résultat : Victoire."),
                "journal de victoire corrige");
        verifier(!vueVictoire.getJournal().contains("victoire."),
                "ancien texte 'victoire' supprime");

        GameState etatDefaite = new GameState();
        Guerrier fragile = new Guerrier("Fragile");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etatDefaite.setPersonnage(fragile);
        ControleurCombat defaite = new ControleurCombat(etatDefaite,
                new Archer("Vainqueur"), selection(ActionCombat.ATTAQUER),
                new Hasard(7), null);
        CombatPanel vueDefaite = new CombatPanel(defaite);
        defaite.jouer(ActionCombat.DEFENDRE);

        verifier(vueDefaite.getResultat().startsWith("Défaite"),
                "defaite affichee avec accent et majuscule");
        verifier(vueDefaite.getMessage().equals("Défaite !"), "message final de defaite");
        verifier(vueDefaite.getJournal().contains("Résultat : Défaite."),
                "journal de defaite corrige");
        verifier(!vueDefaite.getJournal().contains("defaite."),
                "ancien texte 'defaite' supprime");
        verifier(vueDefaite.getResultat().contains("Vainqueur"),
                "vainqueur nomme dans le resultat final");
    }

    /** Vérifie l'absence de sélection, le fond sombre et le défilement. */
    private static void testJournal() {
        GameState etat = new GameState();
        etat.setPersonnage(new Mage("Journaliste"));
        ControleurCombat controleur = new ControleurCombat(etat, new Guerrier("Témoin"),
                selection(ActionCombat.DEFENDRE), new Hasard(13), null);
        CombatPanel vue = new CombatPanel(controleur);

        verifier(!vue.isJournalSelectionne(), "aucune selection au depart");
        verifier(vue.getPositionCurseurJournal() == vue.getJournal().length(),
                "curseur place a la fin du journal initial");

        String avant = vue.getJournal();
        for (int i = 0; i < 12; i++) {
            vue.getBoutonDefendre().doClick();
            verifier(!vue.isJournalSelectionne(), "aucune selection apres action " + (i + 1));
        }
        String apres = vue.getJournal();
        verifier(apres.length() > avant.length(), "evenements de combat conserves");
        verifier(apres.contains("Tour 12 - Journaliste"), "douze tours complets journalises");
        verifier(vue.getPositionCurseurJournal() == apres.length(),
                "defilement automatique vers le dernier evenement");
    }

    private static void creerPersonnage(MainFrame frame, String nom, int indexClasse) {
        bouton(frame, "Nouvelle partie").doClick();
        NouvellePartiePanel vue = frame.getNouvellePartiePanel();
        trouver(vue, JTextField.class).get(0).setText(nom);
        trouver(vue, JToggleButton.class).get(indexClasse).doClick();
        bouton(vue, "Valider la creation").doClick();
    }

    private static final class ActionFixe implements interfaces.SelecteurAction {
        private final ActionCombat action;

        ActionFixe(ActionCombat action) {
            this.action = action;
        }

        @Override
        public ActionCombat choisirAction(Personnage acteur) {
            return action;
        }

        @Override
        public model.Competence choisirCompetence(Personnage acteur) {
            return null;
        }
    }

    private static interfaces.SelecteurAction selection(ActionCombat action) {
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
