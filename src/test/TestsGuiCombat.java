package test;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import combat.ResultatCombat;
import gui.ApercuCombat;
import gui.CombatPanel;
import gui.CombatPanel.CoteAnimation;
import gui.CombatPanel.EtatAnimation;
import gui.CombatPanel.EtatIdle;
import gui.CombatPanel.StyleAttaque;
import gui.CombatPanel.StyleDefense;
import gui.CombatPanel.StyleSpecial;
import gui.ControleurCombat;
import gui.GameState;
import gui.MainFrame;
import gui.NouvellePartiePanel;
import gui.Theme;
import interfaces.SelecteurAction;
import model.ActionCombat;
import model.Archer;
import model.Competence;
import model.DifficulteIA;
import model.Guerrier;
import model.Mage;
import model.Paladin;
import model.Personnage;
import service.SelecteurActionStrategique;
import util.Hasard;

/**
 * Tests permanents de l'écran de combat Swing, sans JUnit.
 *
 * <p>Ils couvrent la transition création → combat, l'affichage des deux
 * combattants, les quatre actions, l'alternance des tours, le blocage des
 * actions invalides et l'affichage de la victoire ou de la défaite. L'IA est
 * remplacée par un {@link SelecteurAction} déterministe : aucune règle n'est
 * dupliquée dans le test, seul le moteur {@code combat.Combat} est utilisé.</p>
 *
 * <p>Dans Eclipse : Run As > Java Application.</p>
 */
public final class TestsGuiCombat {

    private static int verifications = 0;

    private TestsGuiCombat() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS GUI - COMBAT ===");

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
            System.out.println("ECHEC DES TESTS GUI COMBAT : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications + " VERIFICATIONS GUI COMBAT REUSSIES ===");
        System.out.println("TOUS LES TESTS GUI COMBAT PASSENT");
    }

    private static void executer() {
        testTransitionEtAffichage();
        testActionsEtTours();
        testActionsInvalides();
        testCompetencesPhase6Gui();
        testDifficulteIACombat();
        testVictoireEtDefaite();
        testFondForestEtRedimensionnement();
        testSpritesFantasyHd();
        testAnimationAttaque();
        testAnimationAttaqueGuerrierSpecifique();
        testAnimationAttaqueMageSpecifique();
        testAnimationAttaqueArcherSpecifique();
        testAnimationAttaquePaladinSpecifique();
        testSelectionAttaquePaladinAvantGuerrier();
        testAnimationFinCombatStyles();
        testAnimationFinCombat();
        testAbsenceRegressionDefensesApresAttaque();
        testAnimationDefense();
        testAnimationDefenseDureeEtCompatibilite();
        testAnimationDefenseFinCombat();
        testAnimationDefenseMage();
        testAnimationDefenseArcher();
        testAnimationDefensePaladin();
        testAnimationDefenseDureeToutesClasses();
        testAbsenceBlocageEtRegressionAttaque();
        testReponseEnnemieAttaqueQuatreClasses();
        testReponseEnnemieDefense();
        testReponseEnnemieSpeciales();
        testReactionJoueurEtSynchronisationPv();
        testReponseEnnemieSansDoubleAction();
        testDefaiteAuImpactEnnemi();
        testIdleJoueurEtAdversaire();
        testIdleSuspenduPendantAttaqueEtReprise();
        testIdleAdversaireSuspenduPendantReponse();
        testIdleCompatibiliteDefenseEtSpeciales();
        testIdleHorlogeUniqueEtNonRegression();
    }

    /** Vérifie que la validation de la création affiche réellement le combat. */
    private static void testTransitionEtAffichage() {
        MainFrame frame = new MainFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1160, 740);
        frame.setHasardCombat(new Hasard(23));
        frame.setVisible(true);
        try {
            frame.doLayout();
            frame.validate();

            bouton(frame, "Nouvelle partie").doClick();
            NouvellePartiePanel creation = frame.getNouvellePartiePanel();
            trouver(creation, JTextField.class).get(0).setText("Alice");
            trouver(creation, JToggleButton.class).get(1).doClick();
            bouton(creation, "Valider la creation").doClick();

            verifier(!frame.getMenuPanel().isShowing(), "menu masque apres validation");
            verifier(!creation.isShowing(), "creation quittee apres validation");
            verifier(frame.getCombatPanel() != null, "ecran de combat instancie");
            verifier(frame.getCombatPanel().isShowing(), "ecran de combat affiche");

            CombatPanel vue = frame.getCombatPanel();
            verifier("Alice".equals(vue.getNomJoueur()), "champion affiche");
            verifier("Mage".equals(vue.getClasseJoueur()), "classe du champion affichee");
            verifier(vue.getRessourceJoueur().contains("Mana"), "mana du champion affiche");
            verifier(vue.getPointsVieJoueur().contains("/"), "PV du champion affiches");
            verifier(vue.getNomAdversaire().startsWith("Adversaire "), "adversaire de la fabrique");
            verifier(!vue.getClasseAdversaire().isEmpty(), "classe de l'adversaire affichee");
            verifier(vue.getPointsVieAdversaire().contains("/"), "PV de l'adversaire affiches");
            verifier(!vue.getRessourceAdversaire().isEmpty(), "ressource de l'adversaire affichee");
            verifier(vue.isPortraitPresent(), "portraits locaux des deux combattants");
            verifier("Votre tour".equals(vue.getTour()), "tour du joueur annonce");
            verifier(vue.getJournal().contains("Un adversaire apparait"), "journal initial affiche");

            verifier(vue.getBoutonAttaquer().isEnabled(), "action Attaquer activee");
            verifier(vue.getBoutonDefendre().isEnabled(), "action Defense activee");
            verifier(vue.getBoutonCompetence().isEnabled(), "competence disponible au depart");
            verifier(vue.getBoutonSoigner().isVisible(), "action Soigner proposee a un Mage");

            vue.getBoutonRetour().doClick();
            verifier(frame.getMenuPanel().isShowing(), "retour explicite au menu depuis le combat");
            verifier(!vue.isShowing(), "ecran de combat masque apres retour");
        } finally {
            frame.dispose();
        }
    }

    /** Vérifie les quatre actions et l'alternance des tours via les boutons. */
    private static void testActionsEtTours() {
        GameState etat = new GameState();
        Mage mage = new Mage("Merlin");
        etat.setPersonnage(mage);
        Personnage adversaire = new Guerrier("Garde");
        SelecteurFixe ia = new SelecteurFixe(ActionCombat.DEFENDRE);

        ControleurCombat controleur = new ControleurCombat(
                etat, adversaire, ia, new Hasard(7), null);
        CombatPanel vue = new CombatPanel(controleur);

        verifier(controleur.getCombat().getNombreTours() == 0, "aucun tour avant action");
        verifier(controleur.estTourJoueur(), "joueur commence");

        vue.getBoutonAttaquer().doClick();
        verifier(controleur.getCombat().getNombreTours() == 2, "tour joueur puis tour IA");
        verifier(vue.getJournal().contains("Merlin attaque Garde"), "attaque dans le journal");
        verifier(vue.getJournal().contains("Garde se defend"), "defense IA dans le journal");
        verifier("Votre tour".equals(vue.getTour()), "tour rendu au joueur");
        verifier(controleur.estTourJoueur(), "nouveau tour joueur disponible");

        vue.getBoutonDefendre().doClick();
        verifier(controleur.getCombat().getNombreTours() == 4, "deux tours supplementaires");
        verifier(vue.getJournal().contains("Merlin se defend"), "defense joueur dans le journal");

        int manaAvant = mage.getMana();
        vue.getBoutonCompetence().doClick();
        verifier(vue.getJournal().contains("Merlin utilise Boule de feu"), "competence dans le journal");
        verifier(mage.getMana() < manaAvant, "competence consomme la ressource");

        mage.subirDegats(20, true);
        controleur.jouer(ActionCombat.DEFENDRE);
        verifier(vue.getBoutonSoigner().isEnabled(), "soin active apres blessure");
        int pvAvant = mage.getPointsVie();
        vue.getBoutonSoigner().doClick();
        verifier(mage.getPointsVie() > pvAvant, "soin rend des points de vie");
        verifier(vue.getJournal().contains("se soigne de"), "soin dans le journal");
        verifier(vue.getResultat().isEmpty(), "aucun resultat avant la fin");
    }

    /** Vérifie le refus des actions impossibles sans consommer de tour. */
    private static void testActionsInvalides() {
        GameState etatGuerrier = new GameState();
        Guerrier guerrier = new Guerrier("Gork");
        etatGuerrier.setPersonnage(guerrier);
        ControleurCombat controleurGuerrier = new ControleurCombat(etatGuerrier,
                new Archer("Cible"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(3), null);
        CombatPanel vueGuerrier = new CombatPanel(controleurGuerrier);

        verifier(!vueGuerrier.getBoutonSoigner().isVisible(), "soin masque pour un Guerrier");
        int tours = controleurGuerrier.getCombat().getNombreTours();
        String journal = vueGuerrier.getJournal();
        controleurGuerrier.jouer(ActionCombat.SOIGNER);
        verifier(controleurGuerrier.getApercu().getMessage().contains("ne sait pas se soigner"),
                "refus explicite du soin impossible");
        verifier(controleurGuerrier.getCombat().getNombreTours() == tours,
                "action invalide ne consomme pas de tour");
        verifier(journal.equals(vueGuerrier.getJournal()), "journal inchange apres refus");

        GameState etatPauvre = new GameState();
        Mage pauvre = new Mage("Pauvre", 1);
        etatPauvre.setPersonnage(pauvre);
        ControleurCombat controleurPauvre = new ControleurCombat(etatPauvre,
                new Guerrier("Garde2"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(9), null);
        CombatPanel vuePauvre = new CombatPanel(controleurPauvre);
        ApercuCombat apercu = controleurPauvre.getApercu();

        verifier(apercu.isSpecialProposee(), "competence proposee par la classe Mage");
        verifier(!apercu.isSpecialDisponible(), "competence refusee sans mana suffisant");
        verifier(!vuePauvre.getBoutonCompetence().isEnabled(), "bouton competence desactive");
        verifier(!vuePauvre.getBoutonSoigner().isEnabled(), "bouton soin desactive sans ressource");

        int toursPauvre = controleurPauvre.getCombat().getNombreTours();
        controleurPauvre.jouer(ActionCombat.COMPETENCE_SPECIALE);
        verifier(controleurPauvre.getApercu().getMessage().contains("indisponible"),
                "refus explicite de la competence sans ressource");
        verifier(controleurPauvre.getCombat().getNombreTours() == toursPauvre,
                "competence impossible ne consomme pas de tour");
    }

    /** Vérifie l'affichage et l'usage des compétences signature dans la GUI. */
    private static void testCompetencesPhase6Gui() {
        GameState etatPaladin = new GameState();
        Paladin paladin = new Paladin("P6-Gui-Paladin");
        paladin.subirDegats(40, true);
        etatPaladin.setPersonnage(paladin);
        ControleurCombat controleurPaladin = new ControleurCombat(etatPaladin,
                new Guerrier("P6-Gui-Cible"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(31), null);
        CombatPanel vuePaladin = new CombatPanel(controleurPaladin);

        Competence signature = paladin.getCompetenceSpeciale();
        String affichage = vuePaladin.getCompetenceJoueur();
        verifier(affichage.contains(signature.getNom()), "nom de la competence affiche dans la GUI");
        verifier(affichage.contains("Mana " + signature.getCoutMana()),
                "cout en mana de la competence affiche dans la GUI");
        verifier(affichage.contains("Cooldown 0/" + signature.getCooldownTours()),
                "cooldown de la competence affiche dans la GUI");
        verifier(vuePaladin.getBoutonCompetence().getToolTipText().contains(signature.getNom()),
                "infobulle de competence completee");

        int pvAvant = paladin.getPointsVie();
        int manaAvant = paladin.getMana();
        vuePaladin.getBoutonCompetence().doClick();
        verifier(paladin.getPointsVie() == pvAvant + 12,
                "Soin sacre rend exactement 12 PV via la GUI");
        verifier(paladin.getMana() == manaAvant - 5, "Soin sacre consomme 5 mana via la GUI");
        verifier(vuePaladin.getJournal().contains("P6-Gui-Paladin utilise Soin sacré"),
                "competence du Paladin journalisee dans la GUI");
        verifier(vuePaladin.getCompetenceJoueur().contains("Cooldown 3/3"),
                "cooldown restant rafraichi apres le clic");
        verifier(!vuePaladin.getBoutonCompetence().isEnabled(),
                "competence desactivee pendant son cooldown");

        GameState etatArcher = new GameState();
        Archer archer = new Archer("P6-Gui-Archer");
        etatArcher.setPersonnage(archer);
        ControleurCombat controleurArcher = new ControleurCombat(etatArcher,
                new Guerrier("P6-Gui-Adverse"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(32), null);
        CombatPanel vueArcher = new CombatPanel(controleurArcher);
        verifier(vueArcher.getCompetenceJoueur().contains("Tir multiple"),
                "Tir multiple affiche dans la GUI");
        verifier(vueArcher.getBoutonCompetence().isEnabled(), "Tir multiple disponible au depart");
    }

    /** Vérifie qu'un combat GUI peut piloter l'IA strategique et son journal. */
    private static void testDifficulteIACombat() {
        GameState etat = new GameState();
        Mage joueur = new Mage("P7-Gui-Joueur");
        etat.setPersonnage(joueur);
        etat.setDifficulteIA(DifficulteIA.NORMAL);

        Guerrier adversaire = new Guerrier("P7-Gui-Adversaire");
        SelecteurActionStrategique ia = new SelecteurActionStrategique(
                new Hasard(41), DifficulteIA.NORMAL, joueur);
        ControleurCombat controleur = new ControleurCombat(etat, adversaire, ia,
                DifficulteIA.NORMAL, new Hasard(42), null);
        CombatPanel vue = new CombatPanel(controleur);

        verifier(controleur.getDifficulteIA() == DifficulteIA.NORMAL,
                "difficulte normale conservee par le controleur");
        verifier(controleur.getSelecteurAdversaire() == ia,
                "le selecteur strategique est bien injecte dans le combat");
        verifier(controleur.getCombat().getNombreTours() == 0, "aucun tour avant clic");

        vue.getBoutonAttaquer().doClick();
        verifier(controleur.getCombat().getNombreTours() == 2,
                "tour joueur puis reponse de l'IA strategique");
        verifier(vue.getJournal().contains("P7-Gui-Adversaire"),
                "l'action de l'adversaire est journalisee");
        verifier(!vue.getJournal().contains("estimation")
                        && !vue.getJournal().contains("contexte"),
                "le journal GUI ne revele pas le calcul interne de l'IA");
        verifier(controleur.estTourJoueur(), "le tour revient au joueur apres l'IA");
    }

    /** Vérifie l'affichage de la victoire, de la defaite et le blocage final. */
    private static void testVictoireEtDefaite() {
        GameState etatVictoire = new GameState();
        Mage heros = new Mage("Herros");
        etatVictoire.setPersonnage(heros);
        Guerrier faible = new Guerrier("Faible");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);

        ControleurCombat controleurVictoire = new ControleurCombat(etatVictoire,
                faible, new SelecteurFixe(ActionCombat.ATTAQUER), new Hasard(13), null);
        CombatPanel vueVictoire = new CombatPanel(controleurVictoire);
        controleurVictoire.jouer(ActionCombat.ATTAQUER);

        verifier(controleurVictoire.getCombat().estTermine(), "combat termine par la victoire");
        verifier(controleurVictoire.getApercu().isTerminee(), "apercu marque comme termine");
        verifier(controleurVictoire.getApercu().isVictoire(), "victoire du joueur reconnue");
        verifier(vueVictoire.getResultat().contains("Victoire"), "victoire affichee");
        ResultatCombat resultat = controleurVictoire.getCombat().getResultat();
        verifier(resultat != null && resultat.getVainqueur() == heros, "vainqueur metier correct");
        verifier(!vueVictoire.getBoutonAttaquer().isEnabled(), "actions bloquees apres la fin");

        int tours = controleurVictoire.getCombat().getNombreTours();
        controleurVictoire.jouer(ActionCombat.ATTAQUER);
        verifier(controleurVictoire.getApercu().getMessage().contains("termine"),
                "action refusee apres la fin du combat");
        verifier(controleurVictoire.getCombat().getNombreTours() == tours,
                "aucun tour ajoute apres la fin");

        GameState etatDefaite = new GameState();
        Guerrier fragile = new Guerrier("Fragile");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etatDefaite.setPersonnage(fragile);

        ControleurCombat controleurDefaite = new ControleurCombat(etatDefaite,
                new Archer("Vainqueur"), new SelecteurFixe(ActionCombat.ATTAQUER),
                new Hasard(17), null);
        CombatPanel vueDefaite = new CombatPanel(controleurDefaite);
        controleurDefaite.jouer(ActionCombat.DEFENDRE);

        verifier(controleurDefaite.getCombat().estTermine(), "combat termine par la defaite");
        verifier(!controleurDefaite.getApercu().isVictoire(), "defaite du joueur reconnue");
        verifier(vueDefaite.getResultat().contains("Défaite"), "defaite affichee");
        verifier(controleurDefaite.getCombat().getResultat().getVainqueur().getClasse()
                .equals("Archer"), "vainqueur metier de l'adversaire");
    }

    /** Vérifie le chargement du fond forestier et son rendu après redimensionnement. */
    private static void testFondForestEtRedimensionnement() {
        BufferedImage attendu = Theme.chargerImage("background_forest.png");
        verifier(attendu != null, "background_forest.png charge depuis resources/images");
        verifier(attendu.getWidth() == 1672 && attendu.getHeight() == 941,
                "background_forest.png charge en resolution HD");

        GameState etat = new GameState();
        etat.setPersonnage(new Guerrier("Fond-Heros"));
        ControleurCombat controleur = new ControleurCombat(etat,
                new Archer("Fond-Adversaire"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(29), null);
        CombatPanel vue = new CombatPanel(controleur);

        BufferedImage fond = lireFond(vue);
        verifier(fond != null, "le fond de CombatPanel est charge");
        verifier(fond.getWidth() == attendu.getWidth() && fond.getHeight() == attendu.getHeight(),
                "CombatPanel utilise background_forest.png");
        for (int i = 1; i <= 3; i++) {
            int x = i * attendu.getWidth() / 4;
            int y = i * attendu.getHeight() / 4;
            verifier(fond.getRGB(x, y) == attendu.getRGB(x, y),
                    "fond identique au fichier background_forest.png");
        }

        JFrame frame = new JFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.add(vue);
        frame.setSize(900, 600);
        frame.setVisible(true);
        try {
            frame.doLayout();
            frame.validate();
            int[][] tailles = {{1160, 740}, {880, 600}};
            int[] largeurs = new int[tailles.length];
            for (int i = 0; i < tailles.length; i++) {
                frame.setSize(tailles[i][0], tailles[i][1]);
                frame.doLayout();
                frame.validate();
                largeurs[i] = vue.getWidth();
                BufferedImage capture = new BufferedImage(vue.getWidth(), vue.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = capture.createGraphics();
                vue.paint(g);
                g.dispose();
                verifier(vue.getHeight() > 0 && capture.getWidth() == vue.getWidth()
                        && capture.getHeight() == vue.getHeight(),
                        "fond redessine aux dimensions " + tailles[i][0] + "x" + tailles[i][1]);
                verifier(vue.getBoutonAttaquer().isEnabled(),
                        "actions conservees apres redimensionnement");
            }
            verifier(largeurs[0] != largeurs[1],
                    "le panneau suit la taille de la fenetre");
        } finally {
            frame.dispose();
        }
    }

    /**
     * Vérifie le chargement des cinq sprites HD, leur vrai canal alpha, leur
     * association aux classes et leur rendu dans la scène après redimensionnement.
     */
    private static void testSpritesFantasyHd() {
        String[] chemins = {
            "characters/warrior.png", "characters/mage.png", "characters/archer.png",
            "characters/paladin.png", "characters/enemy.png"
        };
        BufferedImage[] images = new BufferedImage[chemins.length];
        for (int i = 0; i < chemins.length; i++) {
            images[i] = Theme.chargerImage(chemins[i]);
            verifier(images[i] != null, chemins[i] + " charge depuis resources/images/characters");
            verifier(images[i].getWidth() == 1312 && images[i].getHeight() == 1199,
                    chemins[i] + " charge en resolution HD 1312x1199");
            verifier(images[i].getColorModel().hasAlpha(), chemins[i] + " possede un alpha");
            verifier((images[i].getRGB(0, 0) >>> 24) == 0,
                    chemins[i] + " a un fond reellement transparent");
            verifier(compteAlphaPartiel(images[i]) > 1000,
                    chemins[i] + " a des contours antialiasses (pas un damier)");
        }

        verifier(Theme.imagePersonnage("Guerrier").equals("characters/warrior.png"),
                "Guerrier utilise warrior.png");
        verifier(Theme.imagePersonnage("Mage").equals("characters/mage.png"),
                "Mage utilise mage.png");
        verifier(Theme.imagePersonnage("Archer").equals("characters/archer.png"),
                "Archer utilise archer.png");
        verifier(Theme.imagePersonnage("Paladin").equals("characters/paladin.png"),
                "Paladin utilise paladin.png");
        verifier(Theme.imagePersonnage("Inconnu").equals("characters/warrior.png"),
                "classe inconnue repliee sur warrior.png");
        verifier(Theme.imageAdversaire().equals("characters/enemy.png"),
                "adversaire utilise enemy.png");

        GameState etat = new GameState();
        etat.setPersonnage(new Paladin("Sprite-Heros"));
        ControleurCombat controleur = new ControleurCombat(etat,
                new Guerrier("Sprite-Adversaire"), new SelecteurFixe(ActionCombat.DEFENDRE),
                new Hasard(31), null);
        CombatPanel vue = new CombatPanel(controleur);
        Object scene = lireChamp(vue, "scene");
        verifier(scene instanceof java.awt.Component, "scene centrale instanciee");
        verifier(!contientIcone(vue), "anciens petits portraits supprimes du combat");

        BufferedImage spriteJoueur = (BufferedImage) lireChamp(scene, "spriteJoueur");
        BufferedImage spriteAdversaire = (BufferedImage) lireChamp(scene, "spriteAdversaire");
        verifier(memeImage(spriteJoueur, images[3]), "sprite du joueur = paladin.png");
        verifier(memeImage(spriteAdversaire, images[4]), "sprite adverse = enemy.png");
        verifier(vue.isPortraitPresent(), "les deux sprites HD sont charges");

        JFrame frame = new JFrame();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.add(vue);
        frame.setSize(1160, 740);
        frame.setVisible(true);
        try {
            frame.doLayout();
            frame.validate();
            int[][] tailles = {{1160, 740}, {880, 600}, {1500, 900}};
            int largeurPrecedente = -1;
            for (int i = 0; i < tailles.length; i++) {
                frame.setSize(tailles[i][0], tailles[i][1]);
                frame.doLayout();
                frame.validate();
                double[] mesure = mesurerScene((Component) scene);
                String dimension = tailles[i][0] + "x" + tailles[i][1];
                verifier(mesure[6] > 0 && mesure[7] > 0, "scene peinte a " + dimension);
                verifier(mesure[0] > 40, "sprite joueur visible a gauche a " + dimension);
                verifier(mesure[1] > 40, "sprite adverse visible a droite a " + dimension);
                verifier(mesure[2] < mesure[6] / 3, "joueur place a gauche a " + dimension);
                verifier(mesure[3] > 2 * mesure[6] / 3, "adversaire place a droite a " + dimension);
                verifier(mesure[4] > 0.7 && mesure[4] < 1.5,
                        "proportions du joueur conservees a " + dimension);
                verifier(mesure[5] > 0.7 && mesure[5] < 1.5,
                        "proportions de l'adversaire conservees a " + dimension);
                verifier(vue.getBoutonAttaquer().isEnabled(),
                        "actions conservees apres redimensionnement " + dimension);
                verifier((int) mesure[6] != largeurPrecedente,
                        "la scene suit la largeur de la fenetre " + dimension);
                largeurPrecedente = (int) mesure[6];
            }
        } finally {
            frame.dispose();
        }
    }

    /** Vérifie la séquence complète de l'attaque animée, sans double dégât. */
    private static void testAnimationAttaque() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Heros-Anim");
        etat.setPersonnage(heros);
        Archer cible = new Archer("Cible-Anim");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 23, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            double[] positionInitiale = mesurerScene(scene);
            int pvAvant = cible.getPointsVie();
            int toursAvant = controleur.getCombat().getNombreTours();
            String journalAvant = vue.getJournal();

            vue.getBoutonAttaquer().doClick();

            verifier(vue.isAnimationEnCours(), "animation d'attaque declenchee");
            verifier(vue.getEtatAnimation().isEnCours(), "etat d'animation en cours expose");
            verifier(!vue.getEtatAnimation().isImpactEffectue(), "aucun impact avant la frappe");
            verifierBoutonsBloques(vue);
            Timer timer = (Timer) lireChamp(vue, "timerAnimation");
            verifier(timer != null && timer.isRunning(), "Timer Swing pilote l'animation");
            verifier(cible.getPointsVie() == pvAvant, "degats non calcules au clic");
            verifier(controleur.getCombat().getNombreTours() == toursAvant,
                    "tour non consomme au clic");
            verifier(journalAvant.equals(vue.getJournal()), "journal inchange avant l'impact");
            // Les pas suivants sont pilotés manuellement pour être déterministes.
            timer.stop();

            vue.avancerAnimation(100);
            EtatAnimation avance = vue.getEtatAnimation();
            verifier(avance.getAvancee() > 0 && avance.getAvancee() < 1,
                    "sprite du joueur avance progressivement");
            verifier(avance.getBalancier() == 0, "arme encore au repos avant l'elan");
            verifier(cible.getPointsVie() == pvAvant, "PV intacts pendant l'avancee");
            verifier(lireAvanceeSprite(vue) > 0, "scene recoit l'avancee");

            vue.avancerAnimation(300);
            EtatAnimation elan = vue.getEtatAnimation();
            verifier(elan.getAvancee() == 1 && elan.getBalancier() > 0,
                    "mouvement d'arme declenche avant l'impact");
            verifier(!elan.isImpactEffectue(), "toujours aucun impact avant 360 ms");
            verifier(cible.getPointsVie() == pvAvant, "PV toujours intacts avant l'impact");

            vue.avancerAnimation(360);
            EtatAnimation impact = vue.getEtatAnimation();
            verifier(impact.isImpactEffectue(), "impact applique a l'instant prevu");
            verifier(cible.getPointsVie() < pvAvant, "PV de la cible mis a jour apres l'impact");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "tour joueur puis reponse IA executes une seule fois");
            verifier(vue.getJournal().contains(heros.getNom() + " attaque " + cible.getNom()),
                    "attaque journalisee apres l'impact");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque ") == 1,
                    "une seule attaque metier dans le journal");
            int pvApresImpact = cible.getPointsVie();

            vue.avancerAnimation(420);
            EtatAnimation effet = vue.getEtatAnimation();
            verifier(effet.getFlash() > 0, "effet de coup affiche a l'impact");
            verifier(effet.getRecul() > 0, "adversaire recule visuellement");
            verifier(effet.isClignotement(), "adversaire clignote sous le coup");
            verifier(lireReculSprite(vue) > 0, "scene recoit le recul");

            // Des ticks supplémentaires et un double clic ne doivent pas
            // recalculer les dégâts ni consommer un nouveau tour.
            vue.avancerAnimation(360);
            vue.avancerAnimation(500);
            vue.getBoutonAttaquer().doClick();
            verifier(cible.getPointsVie() == pvApresImpact,
                    "aucun double calcul de degats pendant l'animation");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "aucun tour supplementaire pendant l'animation");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque ") == 1,
                    "double clic sans attaque supplementaire");

            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation terminee apres le retour");
            verifier(vue.getEtatAnimation().getAvancee() == 0,
                    "etat d'animation remis a zero");
            verifier(lireAvanceeSprite(vue) == 0 && lireReculSprite(vue) == 0,
                    "sprite attaquant revenu a sa position initiale");
            double[] positionFinale = mesurerScene(scene);
            verifier(Math.abs(positionFinale[2] - positionInitiale[2]) < 2,
                    "position initiale du sprite joueur restauree a l'ecran");
            verifier(controleur.estTourJoueur(), "tour rendu au joueur apres l'animation");
            verifier("Votre tour".equals(vue.getTour()), "tour suivant annonce normalement");
            verifierBoutonsActifs(vue);
            verifier(lireBarre(vue, "panneauAdversaire", "barrePv")
                    == controleur.getApercu().getAdversaire().getPourcentageVie(),
                    "barre PV finale synchronisee avec le modele");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'avancée, le slash métallique et l'impact du Guerrier. */
    private static void testAnimationAttaqueGuerrierSpecifique() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Attaque-Guerrier");
        etat.setPersonnage(heros);
        Archer cible = new Archer("Cible-Guerrier");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 71, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int metalDroiteAvant = compterCouleurDans(scene, "metal",
                    scene.getWidth() / 2, scene.getWidth());
            int metalEffetAvant = compterCouleurDans(scene, "metal",
                    (int) (scene.getWidth() * 0.40), (int) (scene.getWidth() * 0.50));
            int pvAvant = cible.getPointsVie();
            int toursAvant = controleur.getCombat().getNombreTours();

            vue.getBoutonAttaquer().doClick();
            verifier(vue.getEtatAnimation().getStyleAttaque() == StyleAttaque.GUERRIER,
                    "style d'attaque Guerrier selectionne");
            verifier(vue.getEtatAnimation().getStyleDefense() == null,
                    "aucun style de defense sur l'attaque Guerrier");
            verifier(!vue.getEtatAnimation().isActionEffectuee(),
                    "degats non calcules au clic Guerrier");
            verifierBoutonsBloques(vue);
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(300);
            EtatAnimation preparation = vue.getEtatAnimation();
            verifier(preparation.getPreparation() > 0 && preparation.getFrappe() == 0,
                    "elan d'armee avant la frappe Guerrier");
            verifier(preparation.getEtincellesAttaque() == 0,
                    "etincelles absentes avant le contact");
            verifier(cible.getPointsVie() == pvAvant, "PV intacts avant la frappe Guerrier");

            vue.avancerAnimation(360);
            EtatAnimation impact = vue.getEtatAnimation();
            verifier(impact.isImpactEffectue() && impact.getExplosion() > 0,
                    "impact visuel et metier synchronises pour le Guerrier");
            verifier(cible.getPointsVie() < pvAvant, "degats reels a la frappe Guerrier");
            verifier(impact.getFrappe() > 0 && impact.getEtincellesAttaque() > 0,
                    "slash et etincelles metalliques declenches");
            int pvApresImpact = cible.getPointsVie();

            vue.avancerAnimation(420);
            EtatAnimation contact = vue.getEtatAnimation();
            verifier(contact.getFlash() > 0 && contact.getRecul() > 0,
                    "recul leger de la cible conserve a l'impact");
            int metalEffetApres = compterCouleurDans(scene, "metal",
                    (int) (scene.getWidth() * 0.40), (int) (scene.getWidth() * 0.50));
            int metalDroiteApres = compterCouleurDans(scene, "metal",
                    scene.getWidth() / 2, scene.getWidth());
            verifier(metalEffetApres > metalEffetAvant + 20,
                    "slash metallique visible au contact ("
                            + metalEffetAvant + " -> " + metalEffetApres + ")");
            verifier(metalDroiteApres > metalDroiteAvant + 20,
                    "etincelles visibles jusqu'a la cible ("
                            + metalDroiteAvant + " -> " + metalDroiteApres + ")");

            vue.avancerAnimation(360);
            vue.avancerAnimation(500);
            vue.getBoutonAttaquer().doClick();
            verifier(cible.getPointsVie() == pvApresImpact,
                    "aucun deuxieme calcul de degats Guerrier");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + cible.getNom()) == 1,
                    "une seule attaque Guerrier dans le journal");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "deux tours seulement pour l'attaque Guerrier");

            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation Guerrier terminee");
            verifier(vue.getEtatAnimation().getAvancee() == 0
                            && vue.getEtatAnimation().getFrappe() == 0
                            && vue.getEtatAnimation().getEtincellesAttaque() == 0,
                    "effets Guerrier remis a zero");
            verifier(lireAvanceeSprite(vue) == 0 && lireReculSprite(vue) == 0,
                    "scene Guerrier revenue au repos");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'incantation, le projectile violet et l'impact du Mage. */
    private static void testAnimationAttaqueMageSpecifique() {
        GameState etat = new GameState();
        Mage heros = new Mage("Attaque-Mage");
        etat.setPersonnage(heros);
        Guerrier cible = new Guerrier("Cible-Mage");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 73, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int violetGaucheAvant = compterCouleur(scene, "violet");
            int violetDroiteAvant = compterCouleurDans(scene, "violet",
                    scene.getWidth() / 2, scene.getWidth());
            int pvAvant = cible.getPointsVie();

            vue.getBoutonAttaquer().doClick();
            verifier(vue.getEtatAnimation().getStyleAttaque() == StyleAttaque.MAGE,
                    "style d'attaque Mage selectionne");
            verifier(cible.getPointsVie() == pvAvant, "degats diffères au clic Mage");
            verifierBoutonsBloques(vue);
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(240);
            EtatAnimation incantation = vue.getEtatAnimation();
            verifier(incantation.getPreparation() > 0.5,
                    "incantation du Mage avant le lancer");
            verifier(!incantation.isProjectileActif() && incantation.getProjectile() == 0,
                    "boule encore en main, aucun projectile en vol");
            verifier(compterCouleur(scene, "violet") > violetGaucheAvant + 20,
                    "boule d'energie violette visible dans la main");
            verifier(cible.getPointsVie() == pvAvant, "PV intacts pendant l'incantation");

            vue.avancerAnimation(330);
            EtatAnimation vol = vue.getEtatAnimation();
            verifier(vol.isProjectileActif() && vol.getProjectile() > 0
                            && vol.getProjectile() < 1,
                    "projectile magique en trajectoire");
            verifier(cible.getPointsVie() == pvAvant, "degats toujours diffères en vol");
            verifier(lireEffetSprite(vue, "projectileAttaque") == vol.getProjectile(),
                    "la scene recoit la position du projectile");

            vue.avancerAnimation(360);
            EtatAnimation arrivee = vue.getEtatAnimation();
            verifier(arrivee.isProjectileActif() && arrivee.getProjectile() == 1,
                    "projectile Mage atteint visuellement la cible");
            verifier(arrivee.getExplosion() > 0 && cible.getPointsVie() < pvAvant,
                    "impact violet synchronise avec les degats reels");
            int pvApresImpact = cible.getPointsVie();

            vue.avancerAnimation(430);
            EtatAnimation explosion = vue.getEtatAnimation();
            verifier(!explosion.isProjectileActif() && explosion.getExplosion() > 0,
                    "projectile dissous dans l'impact");
            verifier(compterCouleurDans(scene, "violet", scene.getWidth() / 2,
                    scene.getWidth()) > violetDroiteAvant + 40,
                    "impact magique violet visible cote cible");

            vue.avancerAnimation(360);
            vue.getBoutonAttaquer().doClick();
            verifier(cible.getPointsVie() == pvApresImpact,
                    "aucun deuxieme calcul de degats Mage");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + cible.getNom()) == 1,
                    "une seule attaque Mage dans le journal");
            verifier(controleur.getCombat().getNombreTours() == 2,
                    "tour Mage et reponse IA executes une seule fois");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getProjectile() == 0 && !fin.isProjectileActif()
                            && fin.getPreparation() == 0 && fin.getExplosion() == 0,
                    "projectile et incantation Mage entierement effaces");
            verifier(compterCouleur(scene, "violet") <= violetGaucheAvant + 10,
                    "aucun residu violet cote joueur");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'arc tendu, la flèche en vol et son impact lumineux. */
    private static void testAnimationAttaqueArcherSpecifique() {
        GameState etat = new GameState();
        Archer heros = new Archer("Attaque-Archer");
        etat.setPersonnage(heros);
        Guerrier cible = new Guerrier("Cible-Archer");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 75, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int sillageGaucheAvant = compterCouleur(scene, "sillage");
            int sillageDroiteAvant = compterCouleurDans(scene, "sillage",
                    scene.getWidth() / 2, scene.getWidth());
            int pvAvant = cible.getPointsVie();

            vue.getBoutonAttaquer().doClick();
            verifier(vue.getEtatAnimation().getStyleAttaque() == StyleAttaque.ARCHER,
                    "style d'attaque Archer selectionne");
            verifier(cible.getPointsVie() == pvAvant, "degats diffères au clic Archer");
            verifierBoutonsBloques(vue);
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(280);
            EtatAnimation tension = vue.getEtatAnimation();
            verifier(tension.getPreparation() > 0.5 && !tension.isProjectileActif(),
                    "arc leve et tendu avant le tir");
            verifier(compterCouleur(scene, "sillage") > sillageGaucheAvant + 20,
                    "arc et fleche visibles cote joueur");
            verifier(cible.getPointsVie() == pvAvant, "PV intacts pendant la tension");

            vue.avancerAnimation(330);
            EtatAnimation vol = vue.getEtatAnimation();
            verifier(vol.isProjectileActif() && vol.getProjectile() > 0
                            && vol.getProjectile() < 1,
                    "fleche animee sur sa trajectoire");
            verifier(lireEffetSprite(vue, "projectileAttaque") == vol.getProjectile(),
                    "la scene recoit la position de la fleche");
            verifier(cible.getPointsVie() == pvAvant, "degats toujours diffères en vol");

            vue.avancerAnimation(360);
            EtatAnimation arrivee = vue.getEtatAnimation();
            verifier(arrivee.isProjectileActif() && arrivee.getProjectile() == 1,
                    "fleche Archer atteint visuellement la cible");
            verifier(arrivee.getExplosion() > 0 && cible.getPointsVie() < pvAvant,
                    "impact de fleche synchronise avec les degats reels");
            int pvApresImpact = cible.getPointsVie();

            vue.avancerAnimation(430);
            verifier(!vue.getEtatAnimation().isProjectileActif(),
                    "fleche disparue apres l'impact");
            verifier(compterCouleurDans(scene, "sillage", scene.getWidth() / 2,
                    scene.getWidth()) > sillageDroiteAvant + 40,
                    "impact lumineux visible cote cible");

            vue.avancerAnimation(360);
            vue.getBoutonAttaquer().doClick();
            verifier(cible.getPointsVie() == pvApresImpact,
                    "aucun deuxieme calcul de degats Archer");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + cible.getNom()) == 1,
                    "une seule attaque Archer dans le journal");
            verifier(controleur.getCombat().getNombreTours() == 2,
                    "tour Archer et reponse IA executes une seule fois");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getProjectile() == 0 && fin.getPreparation() == 0
                            && fin.getExplosion() == 0,
                    "arc, fleche et impact Archer effaces");
            verifier(compterCouleur(scene, "sillage") <= sillageGaucheAvant + 10,
                    "aucun residu lumineux cote joueur");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie le marteau sacré, la charge dorée et l'explosion du Paladin. */
    private static void testAnimationAttaquePaladinSpecifique() {
        GameState etat = new GameState();
        Paladin heros = new Paladin("Attaque-Paladin");
        etat.setPersonnage(heros);
        Archer cible = new Archer("Cible-Paladin");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 77, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int orGaucheAvant = compterCouleur(scene, "or");
            int orDroiteAvant = compterCouleurDans(scene, "or",
                    scene.getWidth() / 2, scene.getWidth());
            int pvAvant = cible.getPointsVie();

            vue.getBoutonAttaquer().doClick();
            verifier(vue.getEtatAnimation().getStyleAttaque() == StyleAttaque.PALADIN,
                    "Paladin selectionne avant le style Guerrier heredite");
            verifier(cible.getPointsVie() == pvAvant, "degats diffères au clic Paladin");
            verifierBoutonsBloques(vue);
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(300);
            EtatAnimation charge = vue.getEtatAnimation();
            verifier(charge.getPreparation() > 0.5 && charge.getFrappe() == 0,
                    "marteau leve et energie dorée en charge");
            verifier(compterCouleur(scene, "or") > orGaucheAvant + 40,
                    "charge sacree visible cote Paladin");
            verifier(cible.getPointsVie() == pvAvant, "PV intacts pendant la charge");

            vue.avancerAnimation(360);
            EtatAnimation impact = vue.getEtatAnimation();
            verifier(impact.getFrappe() > 0 && impact.getExplosion() > 0
                            && cible.getPointsVie() < pvAvant,
                    "frappe puissante et explosion synchronisees avec les degats");
            int pvApresImpact = cible.getPointsVie();

            vue.avancerAnimation(430);
            verifier(vue.getEtatAnimation().getExplosion() > 0,
                    "explosion lumineuse encore visible apres l'impact");
            verifier(compterCouleurDans(scene, "or", scene.getWidth() / 2,
                    scene.getWidth()) > orDroiteAvant + 40,
                    "explosion doree visible cote cible");

            vue.avancerAnimation(360);
            vue.getBoutonAttaquer().doClick();
            verifier(cible.getPointsVie() == pvApresImpact,
                    "aucun deuxieme calcul de degats Paladin");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + cible.getNom()) == 1,
                    "une seule attaque Paladin dans le journal");
            verifier(controleur.getCombat().getNombreTours() == 2,
                    "tour Paladin et reponse IA executes une seule fois");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getPreparation() == 0 && fin.getFrappe() == 0
                            && fin.getExplosion() == 0,
                    "marteau, charge et explosion Paladin effaces");
            verifier(compterCouleur(scene, "or") <= orGaucheAvant + 10,
                    "aucun residu dore cote joueur");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie explicitement l'ordre Paladin avant Guerrier pour l'attaque. */
    private static void testSelectionAttaquePaladinAvantGuerrier() {
        GameState etatPaladin = new GameState();
        etatPaladin.setPersonnage(new Paladin("Choix-Paladin"));
        JFrame[] fenetrePaladin = new JFrame[1];
        CombatPanel vuePaladin = preparerVueAnimee(etatPaladin,
                new Guerrier("Adversaire-Choix-Paladin"),
                new SelecteurFixe(ActionCombat.DEFENDRE), 79, fenetrePaladin);
        try {
            vuePaladin.getBoutonAttaquer().doClick();
            verifier(vuePaladin.getEtatAnimation().getStyleAttaque()
                            == StyleAttaque.PALADIN,
                    "Paladin héritant de Guerrier conserve son style d'attaque");
            ((Timer) lireChamp(vuePaladin, "timerAnimation")).stop();
            vuePaladin.avancerAnimation(900);
        } finally {
            fenetrePaladin[0].dispose();
        }

        GameState etatGuerrier = new GameState();
        etatGuerrier.setPersonnage(new Guerrier("Choix-Guerrier"));
        JFrame[] fenetreGuerrier = new JFrame[1];
        CombatPanel vueGuerrier = preparerVueAnimee(etatGuerrier,
                new Mage("Adversaire-Choix-Guerrier"),
                new SelecteurFixe(ActionCombat.DEFENDRE), 80, fenetreGuerrier);
        try {
            vueGuerrier.getBoutonAttaquer().doClick();
            verifier(vueGuerrier.getEtatAnimation().getStyleAttaque()
                            == StyleAttaque.GUERRIER,
                    "Guerrier simple retain son style d'attaque");
            ((Timer) lireChamp(vueGuerrier, "timerAnimation")).stop();
            vueGuerrier.avancerAnimation(900);
        } finally {
            fenetreGuerrier[0].dispose();
        }
    }

    /** Vérifie la victoire et la défaite avec les nouveaux styles d'attaque. */
    private static void testAnimationFinCombatStyles() {
        GameState etatVictoire = new GameState();
        Paladin vainqueur = new Paladin("Vainqueur-Style");
        etatVictoire.setPersonnage(vainqueur);
        Guerrier faible = new Guerrier("Faible-Style");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        JFrame[] fenetreVictoire = new JFrame[1];
        CombatPanel vueVictoire = preparerVueAnimee(etatVictoire, faible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 85, fenetreVictoire);
        try {
            ControleurCombat controleur = vueVictoire.getControleur();
            int histoireAvant = etatVictoire.getHistorique().getCombats().size();
            vueVictoire.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vueVictoire, "timerAnimation")).stop();
            vueVictoire.avancerAnimation(360);
            verifier(controleur.getCombat().estTermine(),
                    "victoire Paladin decidée a l'impact");
            verifier(vueVictoire.getEtatAnimation().getStyleAttaque()
                            == StyleAttaque.PALADIN,
                    "style Paladin conserve jusqu'a la victoire");
            verifier(vueVictoire.getResultat().contains("Victoire"),
                    "victoire affichee apres l'attaque Paladin");
            verifier(etatVictoire.getHistorique().getCombats().size() == histoireAvant + 1,
                    "historique Paladin mis a jour une seule fois");
            vueVictoire.avancerAnimation(900);
            verifierActionsBloqueesApresCombat(vueVictoire);
            vueVictoire.getBoutonAttaquer().doClick();
            verifier(etatVictoire.getHistorique().getCombats().size() == histoireAvant + 1,
                    "aucun doublon d'historique apres la victoire Paladin");
        } finally {
            fenetreVictoire[0].dispose();
        }

        GameState etatDefaite = new GameState();
        Archer fragile = new Archer("Fragile-Style");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etatDefaite.setPersonnage(fragile);
        JFrame[] fenetreDefaite = new JFrame[1];
        CombatPanel vueDefaite = preparerVueAnimee(etatDefaite,
                new Guerrier("Vainqueur-Defaite-Style"),
                new SelecteurFixe(ActionCombat.ATTAQUER), 87, fenetreDefaite);
        try {
            ControleurCombat controleur = vueDefaite.getControleur();
            int histoireAvant = etatDefaite.getHistorique().getCombats().size();
            vueDefaite.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vueDefaite, "timerAnimation")).stop();
            vueDefaite.avancerAnimation(360);
            verifier(controleur.getCombat().estTermine(),
                    "defaite Archer decidée pendant la representation");
            verifier(vueDefaite.getEtatAnimation().getStyleAttaque()
                            == StyleAttaque.ARCHER,
                    "style Archer conserve jusqu'a la defaite");
            verifier(vueDefaite.getResultat().contains("Défaite"),
                    "defaite affichee apres l'attaque Archer");
            verifier(etatDefaite.getHistorique().getCombats().size() == histoireAvant + 1,
                    "historique Archer mis a jour une seule fois");
            vueDefaite.avancerAnimation(900);
            verifierActionsBloqueesApresCombat(vueDefaite);
        } finally {
            fenetreDefaite[0].dispose();
        }
    }

    /** Vérifie que les quatre défenses personnalisées restent intactes. */
    private static void testAbsenceRegressionDefensesApresAttaque() {
        Personnage[] heros = {
                new Guerrier("Regression-Guerrier"),
                new Mage("Regression-Mage"),
                new Archer("Regression-Archer"),
                new Paladin("Regression-Paladin")
        };
        StyleAttaque[] attaques = {
                StyleAttaque.GUERRIER, StyleAttaque.MAGE,
                StyleAttaque.ARCHER, StyleAttaque.PALADIN
        };
        StyleDefense[] defenses = {
                StyleDefense.GUERRIER, StyleDefense.MAGE,
                StyleDefense.ARCHER, StyleDefense.PALADIN
        };
        for (int i = 0; i < heros.length; i++) {
            GameState etat = new GameState();
            etat.setPersonnage(heros[i]);
            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVueAnimee(etat,
                    new Guerrier("Adversaire-Regression-" + i),
                    new SelecteurFixe(ActionCombat.DEFENDRE), 89 + i, fenetre);
            try {
                String classe = heros[i].getClasse();
                vue.getBoutonAttaquer().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();
                verifier(vue.getEtatAnimation().getStyleAttaque() == attaques[i],
                        classe + " : style d'attaque toujours selectionne");
                vue.avancerAnimation(900);
                verifier(!vue.isAnimationEnCours()
                                && vue.getEtatAnimation().getExplosion() == 0
                                && vue.getEtatAnimation().getProjectile() == 0,
                        classe + " : aucune trace d'attaque avant la defense");

                vue.getBoutonDefendre().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();
                verifier(vue.getEtatAnimation().getStyleDefense() == defenses[i],
                        classe + " : style de defense preset");
                verifier(vue.getEtatAnimation().getStyleAttaque() == null,
                        classe + " : style d'attaque efface pour la defense");
                vue.avancerAnimation(180);
                switch (defenses[i]) {
                    case GUERRIER:
                        verifier(vue.getEtatAnimation().getReculeJoueur() > 0,
                                classe + " : recule Guerrier conserve");
                        break;
                    case MAGE:
                        verifier(vue.getEtatAnimation().getCercleMagique() > 0,
                                classe + " : cercle Mage conserve");
                        break;
                    case ARCHER:
                        verifier(vue.getEtatAnimation().getTranslationX() < 0,
                                classe + " : esquive Archer conservee");
                        break;
                    case PALADIN:
                        verifier(vue.getEtatAnimation().getGarde() > 0,
                                classe + " : garde Paladin conservee");
                        break;
                    default:
                        break;
                }
                vue.avancerAnimation(320);
                verifier(vue.getEtatAnimation().isActionEffectuee(),
                        classe + " : defense toujours appliquee a 320 ms");
                verifier(compterOccurrences(vue.getJournal(),
                        heros[i].getNom() + " se defend") == 1,
                        classe + " : une seule defense apres l'attaque");
                vue.avancerAnimation(900);
                verifier(vue.getEtatAnimation().getAura() == 0
                                && vue.getEtatAnimation().getBlocage() == 0,
                        classe + " : effets de defense etouffes en fin de sequence");
                verifierBoutonsActifs(vue);
            } finally {
                fenetre[0].dispose();
            }
        }
    }

    /** Vérifie que la victoire et la défaite restent correctes pendant l'animation. */
    private static void testAnimationFinCombat() {
        GameState etatVictoire = new GameState();
        Mage heros = new Mage("Vainqueur-Anim");
        etatVictoire.setPersonnage(heros);
        Guerrier faible = new Guerrier("Faible-Anim");
        faible.subirDegats(faible.getPointsVieMax() - 1, true);
        JFrame[] fenetreVictoire = new JFrame[1];
        CombatPanel vueVictoire = preparerVueAnimee(etatVictoire, faible,
                new SelecteurFixe(ActionCombat.ATTAQUER), 13, fenetreVictoire);
        try {
            ControleurCombat controleur = vueVictoire.getControleur();
            int histoireAvant = etatVictoire.getHistorique().getCombats().size();
            int toursAvant = controleur.getCombat().getNombreTours();

            vueVictoire.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vueVictoire, "timerAnimation")).stop();
            vueVictoire.terminerAnimation();

            verifier(!vueVictoire.isAnimationEnCours(), "animation terminee sur victoire");
            verifier(controleur.getCombat().estTermine(), "victoire decidée pendant l'impact");
            verifier(vueVictoire.getResultat().contains("Victoire"), "victoire affichee");
            verifier(etatVictoire.getHistorique().getCombats().size() == histoireAvant + 1,
                    "resultat enregistre une seule fois apres l'animation");
            verifierActionsBloqueesApresCombat(vueVictoire);
            vueVictoire.getBoutonAttaquer().doClick();
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 1,
                    "aucun tour ajoute apres la victoire animee");
        } finally {
            fenetreVictoire[0].dispose();
        }

        GameState etatDefaite = new GameState();
        Guerrier fragile = new Guerrier("Fragile-Anim");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etatDefaite.setPersonnage(fragile);
        JFrame[] fenetreDefaite = new JFrame[1];
        CombatPanel vueDefaite = preparerVueAnimee(etatDefaite,
                new Archer("Vainqueur-Anim"), new SelecteurFixe(ActionCombat.ATTAQUER),
                17, fenetreDefaite);
        try {
            ControleurCombat controleur = vueDefaite.getControleur();
            int histoireAvant = etatDefaite.getHistorique().getCombats().size();
            int toursAvant = controleur.getCombat().getNombreTours();

            vueDefaite.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vueDefaite, "timerAnimation")).stop();
            vueDefaite.terminerAnimation();

            verifier(!vueDefaite.isAnimationEnCours(), "animation terminee sur defaite");
            verifier(controleur.getCombat().estTermine(), "defaite decidée pendant l'impact");
            verifier(vueDefaite.getResultat().contains("Défaite"), "defaite affichee");
            verifier(etatDefaite.getHistorique().getCombats().size() == histoireAvant + 1,
                    "defaite enregistree une seule fois apres l'animation");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "attaque joueur puis représailles IA avant la defaite");
            verifierActionsBloqueesApresCombat(vueDefaite);
        } finally {
            fenetreDefaite[0].dispose();
        }
    }

    /** Vérifie la séquence complète de la défense animée, sans double action. */
    private static void testAnimationDefense() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Defenseur-Anim");
        etat.setPersonnage(heros);
        Archer adversaire = new Archer("Adversaire-Defense");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 31, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            double[] positionInitiale = mesurerScene(scene);
            int auraAvant = compterAura(scene);
            int metalAvant = compterCouleur(scene, "metal");
            int toursAvant = controleur.getCombat().getNombreTours();
            String journalAvant = vue.getJournal();

            vue.getBoutonDefendre().doClick();

            verifier(vue.isAnimationEnCours(), "animation de defense declenchee");
            verifier(vue.getEtatAnimation().isEnCours(), "etat de defense en cours expose");
            verifier(vue.getEtatAnimation().getAction() == ActionCombat.DEFENDRE,
                    "action de defense identifiee dans l'etat");
            verifier(vue.getEtatAnimation().getStyleDefense() == StyleDefense.GUERRIER,
                    "style Guerrier selectionne depuis la classe reelle");
            verifier(!vue.getEtatAnimation().isActionEffectuee(),
                    "defense metier non appliquee au clic");
            verifierBoutonsBloques(vue);
            Timer timer = (Timer) lireChamp(vue, "timerAnimation");
            verifier(timer != null && timer.isRunning(), "Timer Swing pilote la defense");
            verifier(controleur.getCombat().getNombreTours() == toursAvant,
                    "aucun tour consomme au clic de defense");
            verifier(journalAvant.equals(vue.getJournal()), "journal inchange avant la garde");
            verifier(!heros.isEnDefense(), "posture metier pas activee au clic");
            timer.stop();

            vue.avancerAnimation(120);
            EtatAnimation posture = vue.getEtatAnimation();
            verifier(posture.getReculeJoueur() > 0 && posture.getReculeJoueur() < 1,
                    "le joueur recule progressivement");
            verifier(posture.getGarde() > 0 && posture.getGarde() < 1,
                    "l'arme se leve progressivement");
            verifier(posture.getAura() == 0, "aucune aura avant la garde");
            verifier(lireReculJoueurSprite(vue) > 0, "la scene recoit le recule du joueur");
            verifier(!heros.isEnDefense(), "defense metier encore inactive pendant le recule");

            vue.avancerAnimation(260);
            EtatAnimation gardeAvant = vue.getEtatAnimation();
            verifier(gardeAvant.getReculeJoueur() == 1 && gardeAvant.getGarde() == 1,
                    "posture defensive completement adoptee");
            verifier(gardeAvant.getAura() == 0 && !gardeAvant.isActionEffectuee(),
                    "aura et action metier attendent l'instant de la garde");

            vue.avancerAnimation(320);
            EtatAnimation garde = vue.getEtatAnimation();
            verifier(garde.isActionEffectuee(), "action DEFENDRE appliquee a l'instant prevu");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " se defend") == 1,
                    "une seule defense metier dans le journal");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "tour joueur puis reponse IA executes une seule fois");
            verifier(heros.isEnDefense(), "defense activee par le moteur existant");
            verifier(garde.getAura() > 0 && garde.isParticulesDefense(),
                    "aura et particules affinees a la garde");
            verifier(compterAura(scene) > auraAvant + 40,
                    "effet de protection visible sur la scene");
            verifier(garde.getBlocage() > 0 && garde.getEtincelles() > 0,
                    "blocage metallique et etincelles propres au Guerrier");
            verifier(compterCouleur(scene, "metal") > metalAvant + 20,
                    "etincelles metalliques visibles au contact");
            int toursApresAction = controleur.getCombat().getNombreTours();
            int pvApresAction = heros.getPointsVie();

            vue.avancerAnimation(320);
            vue.avancerAnimation(500);
            vue.getBoutonDefendre().doClick();
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " se defend") == 1,
                    "aucune defense supplementaire sur un double clic");
            verifier(controleur.getCombat().getNombreTours() == toursApresAction,
                    "aucun tour supplementaire pendant l'animation");
            verifier(heros.getPointsVie() == pvApresAction,
                    "aucun recalcul de degats pendant l'animation");
            verifier(heros.isEnDefense(),
                    "les ticks d'animation ne consomment pas la defense du modele");
            verifierBoutonsBloques(vue);

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(!vue.isAnimationEnCours(), "animation de defense terminee");
            verifier(fin.getAura() == 0 && !fin.isParticulesDefense(),
                    "aura et particules disparues en fin de sequence");
            verifier(fin.getBlocage() == 0 && fin.getEtincelles() == 0,
                    "etincelles Guerrier etouffees en fin de sequence");
            verifier(lireReculJoueurSprite(vue) == 0 && lireGardeSprite(vue) == 0,
                    "posture de defense visuelle remise a zero");
            verifier(compterAura(scene) <= auraAvant + 10, "aura plus visible a l'ecran");
            verifier(heros.isEnDefense(),
                    "la fin de l'animation n'expire pas le bonus de defense du modele");
            verifier(controleur.estTourJoueur(), "tour rendu au joueur apres la defense");
            verifier("Votre tour".equals(vue.getTour()), "tour suivant annonce normalement");
            verifierBoutonsActifs(vue);
            double[] positionFinale = mesurerScene(scene);
            verifier(Math.abs(positionFinale[2] - positionInitiale[2]) < 2,
                    "position initiale du sprite joueur restauree");
        } finally {
            fenetre[0].dispose();
        }
    }

    /**
     * Vérifie que l'aura reste un simple effet visuel : la défense réelle est
     * consommée par la prochaine attaque reçue, jamais par la fin du dessin.
     * Vérifie aussi qu'une attaque animée repart proprement après une défense.
     */
    private static void testAnimationDefenseDureeEtCompatibilite() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Defenseur-Duree");
        etat.setPersonnage(heros);
        Guerrier adversaire = new Guerrier("Adversaire-Duree");
        SelecteurVariable ia = new SelecteurVariable(ActionCombat.DEFENDRE);
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire, ia, 37, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            int toursAvant = controleur.getCombat().getNombreTours();
            int pvAvant = heros.getPointsVie();

            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(900);

            verifier(heros.isEnDefense(),
                    "defense encore active apres animation sans attaque adverse");
            verifier(heros.getPointsVie() == pvAvant,
                    "aucun degat quand l'adversaire se defend aussi");
            verifier(vue.getEtatAnimation().getAura() == 0,
                    "aura disparue alors que le bonus metier reste actif");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "deux tours consommes pour la defense animee");

            ia.setAction(ActionCombat.ATTAQUER);
            int pvAvantAttaque = heros.getPointsVie();
            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(320);

            verifier(!heros.isEnDefense(),
                    "defense consommee des l'attaque adverse, sans attendre la fin du dessin");
            verifier(heros.getPointsVie() < pvAvantAttaque,
                    "degats appliques par la logique metier existante");
            verifier(vue.getEtatAnimation().getAura() > 0,
                    "l'aura visuelle peut rester apres consommation du bonus");
            vue.avancerAnimation(900);
            verifier(!heros.isEnDefense(),
                    "la disparition de l'aura ne prolonge ni ne restaure la defense");

            ia.setAction(ActionCombat.DEFENDRE);
            int toursAvantAttaque = controleur.getCombat().getNombreTours();
            int pvCibleAvant = adversaire.getPointsVie();
            vue.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(360);

            verifier(vue.getEtatAnimation().getAction() == ActionCombat.ATTAQUER,
                    "animation d'attaque redemarree apres la defense");
            verifier(vue.getEtatAnimation().getReculeJoueur() == 0
                            && vue.getEtatAnimation().getAura() == 0,
                    "aucun residu visuel de la defense precedente");
            verifier(adversaire.getPointsVie() < pvCibleAvant,
                    "attaque animee toujours fonctionnelle apres une defense");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + adversaire.getNom()) == 1,
                    "une seule attaque metier apres la defense");

            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation d'attaque terminee normalement");
            verifier(controleur.getCombat().getNombreTours() == toursAvantAttaque + 2,
                    "continuite des tours apres la defense");
            verifier(controleur.estTourJoueur(), "tour rendu au joueur");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie la défense animée lorsque la réponse adverse met fin au combat. */
    private static void testAnimationDefenseFinCombat() {
        GameState etat = new GameState();
        Guerrier fragile = new Guerrier("Defenseur-Fin");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etat.setPersonnage(fragile);
        Archer vainqueur = new Archer("Vainqueur-Defense");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, vainqueur,
                new SelecteurFixe(ActionCombat.ATTAQUER), 41, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            int histoireAvant = etat.getHistorique().getCombats().size();
            int toursAvant = controleur.getCombat().getNombreTours();

            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.terminerAnimation();

            verifier(!vue.isAnimationEnCours(), "animation de defense terminee sur defaite");
            verifier(controleur.getCombat().estTermine(), "defaite decidée pendant la garde");
            verifier(vue.getResultat().contains("Défaite"), "defaite affichee");
            verifier(etat.getHistorique().getCombats().size() == histoireAvant + 1,
                    "resultat enregistre une seule fois");
            verifier(!fragile.isEnDefense(), "defense consommee par l'attaque fatale");
            verifier(vue.getEtatAnimation().getAura() == 0, "aura effacee en fin de combat");
            verifierActionsBloqueesApresCombat(vue);

            vue.getBoutonDefendre().doClick();
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "aucun tour ajoute apres la defaite animee");
            verifier(etat.getHistorique().getCombats().size() == histoireAvant + 1,
                    "aucun doublon d'historique apres clic supplementaire");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie le bouclier violet et le cercle magique propres au Mage. */
    private static void testAnimationDefenseMage() {
        GameState etat = new GameState();
        Mage mage = new Mage("Defenseur-Mage");
        etat.setPersonnage(mage);
        Guerrier adversaire = new Guerrier("Adversaire-Mage");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 43, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int violetAvant = compterCouleur(scene, "violet");
            int toursAvant = controleur.getCombat().getNombreTours();

            vue.getBoutonDefendre().doClick();
            verifier(vue.getEtatAnimation().getStyleDefense() == StyleDefense.MAGE,
                    "style Mage selectionne depuis la classe reelle");
            verifier(!vue.getEtatAnimation().isActionEffectuee(),
                    "action Mage differee jusqu'a la garde");
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(260);
            EtatAnimation incantation = vue.getEtatAnimation();
            verifier(incantation.getCercleMagique() > 0,
                    "cercle magique trace pendant l'incantation");
            verifier(incantation.getAura() == 0,
                    "bouclier violet absent avant la garde metier");
            verifier(lireEffetSprite(vue, "cercleMagique") > 0,
                    "la scene recoit le cercle magique");

            vue.avancerAnimation(320);
            EtatAnimation garde = vue.getEtatAnimation();
            verifier(garde.isActionEffectuee(), "defense Mage appliquee a 320 ms");
            verifier(compterOccurrences(vue.getJournal(),
                    mage.getNom() + " se defend") == 1,
                    "une seule defense Mage dans le journal");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "tour Mage et reponse IA executes une seule fois");
            verifier(garde.getAura() > 0 && garde.getCercleMagique() > 0
                            && garde.isParticulesDefense(),
                    "bouclier violet, cercle et particules actifs a la garde");
            verifier(compterCouleur(scene, "violet") > violetAvant + 40,
                    "bouclier violet visible sur la scene");

            vue.avancerAnimation(430);
            EtatAnimation pleinBouclier = vue.getEtatAnimation();
            verifier(pleinBouclier.getAura() > 0.8,
                    "bouclier magique monte en puissance apres la garde");
            verifier(compterCouleur(scene, "violet") > violetAvant + 40,
                    "bouclier magique toujours visible a 430 ms");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getAura() == 0 && fin.getCercleMagique() == 0
                            && !fin.isParticulesDefense(),
                    "bouclier et cercle progressivement dissipes");
            verifier(compterCouleur(scene, "violet") <= violetAvant + 10,
                    "plus aucun violet magique a l'ecran");
            verifier(mage.isEnDefense(),
                    "la dissipation visuelle ne retire pas le bonus Mage");
            verifier(controleur.estTourJoueur() && controleur.getCombat().getNombreTours()
                    == toursAvant + 2, "tour rendu apres la defense Mage");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'esquive latérale et les images rémanentes de l'Archer. */
    private static void testAnimationDefenseArcher() {
        GameState etat = new GameState();
        Archer archer = new Archer("Defenseur-Archer");
        etat.setPersonnage(archer);
        Guerrier adversaire = new Guerrier("Adversaire-Archer");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 47, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            double[] positionInitiale = mesurerScene(scene);
            int toursAvant = controleur.getCombat().getNombreTours();

            vue.getBoutonDefendre().doClick();
            verifier(vue.getEtatAnimation().getStyleDefense() == StyleDefense.ARCHER,
                    "style Archer selectionne depuis la classe reelle");
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(120);
            EtatAnimation esquive = vue.getEtatAnimation();
            verifier(esquive.getTranslationX() < -0.5,
                    "esquive laterale rapide de l'Archer");
            verifier(esquive.getAfterimage() > 0.5,
                    "images remanentes pendant l'esquive");
            verifier(esquive.getAura() == 0,
                    "aucun bouclier pour l'esquive de l'Archer");
            verifier(lireEffetSprite(vue, "translationDefense") < -0.5,
                    "la scene recoit le deplacement lateral");
            verifier(mesurerScene(scene)[2] < positionInitiale[2] - 5,
                    "sprite Archer effectivement decale sur la scene");

            vue.avancerAnimation(260);
            EtatAnimation retour = vue.getEtatAnimation();
            verifier(Math.abs(retour.getTranslationX()) < 0.3
                            && retour.getAfterimage() < 0.3,
                    "retour rapide a la position initiale");

            vue.avancerAnimation(320);
            verifier(vue.getEtatAnimation().isActionEffectuee(),
                    "defense Archer appliquee a 320 ms malgre l'esquive");
            verifier(compterOccurrences(vue.getJournal(),
                    archer.getNom() + " se defend") == 1,
                    "une seule defense Archer dans le journal");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "tour Archer et reponse IA executes une seule fois");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getTranslationX() == 0 && fin.getAfterimage() == 0,
                    "aucun residu d'esquive en fin de sequence");
            double[] positionFinale = mesurerScene(scene);
            verifier(Math.abs(positionFinale[2] - positionInitiale[2]) < 2,
                    "position initiale de l'Archer restauree");
            verifier(archer.isEnDefense(),
                    "l'esquive visuelle ne modifie pas le bonus de defense");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'aura sacrée dorée et le symbole lumineux du Paladin. */
    private static void testAnimationDefensePaladin() {
        GameState etat = new GameState();
        Paladin paladin = new Paladin("Defenseur-Paladin");
        etat.setPersonnage(paladin);
        Archer adversaire = new Archer("Adversaire-Paladin");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 53, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            Component scene = (Component) lireChamp(vue, "scene");
            int orAvant = compterCouleur(scene, "or");
            int toursAvant = controleur.getCombat().getNombreTours();

            vue.getBoutonDefendre().doClick();
            verifier(vue.getEtatAnimation().getStyleDefense() == StyleDefense.PALADIN,
                    "style Paladin selectionne avant le Guerrier herite");
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(280);
            EtatAnimation elevation = vue.getEtatAnimation();
            verifier(elevation.getGarde() == 1 && elevation.getSymboleSacre() > 0,
                    "bouclier leve et symbole sacre avant la garde");
            verifier(elevation.getAura() == 0,
                    "aura doree attend l'instant de la garde");

            vue.avancerAnimation(320);
            EtatAnimation garde = vue.getEtatAnimation();
            verifier(garde.isActionEffectuee(), "defense Paladin appliquee a 320 ms");
            verifier(compterOccurrences(vue.getJournal(),
                    paladin.getNom() + " se defend") == 1,
                    "une seule defense Paladin dans le journal");
            verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                    "tour Paladin et reponse IA executes une seule fois");
            verifier(garde.getAura() > 0 && garde.getSymboleSacre() > 0
                            && garde.isParticulesDefense(),
                    "aura doree, symbole et particules sacrees actifs");

            vue.avancerAnimation(430);
            EtatAnimation pleineAura = vue.getEtatAnimation();
            verifier(pleineAura.getAura() == 1 && pleineAura.getSymboleSacre() == 1,
                    "aura et symbole sacres a pleine intensite");
            verifier(compterCouleur(scene, "or") > orAvant + 40,
                    "aura sacree visible sur la scene");

            vue.avancerAnimation(900);
            EtatAnimation fin = vue.getEtatAnimation();
            verifier(fin.getAura() == 0 && fin.getSymboleSacre() == 0,
                    "aura et symbole effaces en fin de sequence");
            verifier(compterCouleur(scene, "or") <= orAvant + 10,
                    "plus d'aura sacree visible a l'ecran");
            verifier(paladin.isEnDefense(),
                    "la fin de l'aura ne retire pas le bonus Paladin");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie, pour les quatre classes, la durée réelle du bonus enDefense. */
    private static void testAnimationDefenseDureeToutesClasses() {
        Personnage[] champion = {
                new Guerrier("Duree-Guerrier"),
                new Mage("Duree-Mage"),
                new Archer("Duree-Archer"),
                new Paladin("Duree-Paladin")
        };
        for (Personnage heros : champion) {
            GameState etat = new GameState();
            etat.setPersonnage(heros);
            Guerrier adversaire = new Guerrier("Adversaire-" + heros.getClasse());
            SelecteurVariable ia = new SelecteurVariable(ActionCombat.DEFENDRE);
            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVueAnimee(etat, adversaire, ia, 59, fenetre);
            try {
                vue.getBoutonDefendre().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();
                vue.avancerAnimation(900);

                verifier(heros.isEnDefense(),
                        heros.getClasse() + " : defense encore active apres l'animation");
                verifier(vue.getEtatAnimation().getAura() == 0,
                        heros.getClasse() + " : effet visuel disparu seul");
                ia.setAction(ActionCombat.ATTAQUER);
                int pvAvant = heros.getPointsVie();

                vue.getBoutonDefendre().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();
                vue.avancerAnimation(320);
                verifier(!heros.isEnDefense(),
                        heros.getClasse() + " : defense consommee par l'attaque recue");
                verifier(heros.getPointsVie() < pvAvant,
                        heros.getClasse() + " : degats appliques par le moteur");

                vue.avancerAnimation(900);
                verifier(!heros.isEnDefense(),
                        heros.getClasse() + " : la fin du dessin ne restaure pas la defense");
            } finally {
                fenetre[0].dispose();
            }
        }
    }

    /** Vérifie l'absence de blocage EDT, de double Timer et de régression attaque. */
    private static void testAbsenceBlocageEtRegressionAttaque() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("NonBlocant");
        etat.setPersonnage(heros);
        Archer adversaire = new Archer("Cible-Test");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 61, fenetre);
        try {
            verifier(SwingUtilities.isEventDispatchThread(), "scenario execute sur l'EDT");
            long debutClic = System.nanoTime();
            vue.getBoutonDefendre().doClick();
            long dureeClicMs = (System.nanoTime() - debutClic) / 1000000L;
            verifier(dureeClicMs < 250, "clic defense non bloquant pour l'EDT");
            verifier(vue.isAnimationEnCours()
                            && !vue.getEtatAnimation().isActionEffectuee(),
                    "action metier differee, sans attente active");
            verifier(((Timer) lireChamp(vue, "timerAnimation")).isRunning(),
                    "un seul Timer Swing actif");

            vue.getBoutonAttaquer().doClick();
            verifier(vue.getEtatAnimation().getAction() == ActionCombat.DEFENDRE,
                    "second clic ignore pendant la defense");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + adversaire.getNom()) == 0,
                    "aucune attaque declenchee par le double clic");

            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(320);
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " se defend") == 1,
                    "unique execution de DEFENDRE apres les ticks");
            vue.avancerAnimation(900);

            int pvAdversaireAvant = adversaire.getPointsVie();
            long debutAttaque = System.nanoTime();
            vue.getBoutonAttaquer().doClick();
            long dureeAttaqueMs = (System.nanoTime() - debutAttaque) / 1000000L;
            verifier(dureeAttaqueMs < 250, "clic attaque non bloquant apres defense");
            EtatAnimation attaque = vue.getEtatAnimation();
            verifier(attaque.getAction() == ActionCombat.ATTAQUER,
                    "animation d'attaque redemarree");
            verifier(attaque.getStyleDefense() == null && attaque.getAura() == 0
                            && attaque.getTranslationX() == 0,
                    "aucun residu visuel de la defense sur l'attaque");
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(360);
            verifier(adversaire.getPointsVie() < pvAdversaireAvant,
                    "degats d'attaque toujours calcules une seule fois");
            verifier(compterOccurrences(vue.getJournal(),
                    heros.getNom() + " attaque " + adversaire.getNom()) == 1,
                    "une seule attaque apres la defense");
            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation d'attaque terminee");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie l'animation de riposte pour les quatre classes d'adversaires. */
    private static void testReponseEnnemieAttaqueQuatreClasses() {
        String[] noms = {"Guerrier", "Mage", "Archer", "Paladin"};
        StyleAttaque[] styles = {StyleAttaque.GUERRIER, StyleAttaque.MAGE,
            StyleAttaque.ARCHER, StyleAttaque.PALADIN};
        for (int i = 0; i < noms.length; i++) {
            GameState etat = new GameState();
            Guerrier heros = new Guerrier("Hero-Ennemi-" + noms[i]);
            etat.setPersonnage(heros);
            Personnage adversaire;
            if (i == 0) {
                adversaire = new Guerrier("Adversaire-G-" + i);
            } else if (i == 1) {
                adversaire = new Mage("Adversaire-M-" + i);
            } else if (i == 2) {
                adversaire = new Archer("Adversaire-A-" + i);
            } else {
                adversaire = new Paladin("Adversaire-P-" + i);
            }
            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVueAnimee(etat, adversaire,
                    new SelecteurFixe(ActionCombat.ATTAQUER), 200 + i, fenetre);
            try {
                ControleurCombat controleur = vue.getControleur();
                String pvAvant = vue.getPointsVieJoueur();
                int toursAvant = controleur.getCombat().getNombreTours();

                vue.getBoutonDefendre().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();

                vue.avancerAnimation(360);
                EtatAnimation avantReponse = vue.getEtatAnimation();
                verifier(avantReponse.getCombattantActif() == CoteAnimation.JOUEUR,
                        "joueur encore actif avant la riposte " + noms[i]);
                verifier(pvAvant.equals(vue.getPointsVieJoueur()),
                        "PV joueur non affiches avant l'impact ennemi " + noms[i]);

                vue.avancerAnimation(620);
                EtatAnimation preparation = vue.getEtatAnimation();
                verifier(preparation.getCombattantActif() == CoteAnimation.ADVERSAIRE,
                        "adversaire devient le combattant actif " + noms[i]);
                verifier(preparation.getActionAdversaire() == ActionCombat.ATTAQUER,
                        "attaque adverse reelle identifiee " + noms[i]);
                verifier(preparation.getAvanceeAdversaire() > 0
                                && preparation.getAvanceeAdversaire() < 1,
                        "adversaire avance progressivement " + noms[i]);
                verifier(preparation.getPreparationAdversaire() > 0,
                        "arme ou sort adverse prepare " + noms[i]);
                verifier(preparation.getStyleAttaqueAdversaire() == styles[i],
                        "style visuel deduit de la classe reelle " + noms[i]);
                verifier(lireEffetSprite(vue, "avanceeEnnemi") > 0,
                        "scene recoit l'avancee adverse " + noms[i]);
                if (i == 1 || i == 2) {
                    verifier(preparation.isProjectileAdversaireActif(),
                            "projectile adverse en vol avant l'impact " + noms[i]);
                }

                vue.avancerAnimation(740);
                EtatAnimation impact = vue.getEtatAnimation();
                verifier(impact.isImpactEnnemiEffectue(),
                        "impact adverse affiche a 740 ms " + noms[i]);
                verifier(impact.getFrappeAdversaire() > 0
                                && impact.getExplosionAdversaire() > 0,
                        "frappe et effet d'impact visibles " + noms[i]);
                verifier(impact.getReculeJoueurImpact() > 0
                                && impact.getFlashJoueur() > 0
                                && impact.isClignotementJoueur(),
                        "reaction joueur : recul, flash et clignotement " + noms[i]);
                verifier(lireEffetSprite(vue, "reculeJoueurImpact") > 0,
                        "scene recoit le recul du joueur " + noms[i]);
                verifier(!pvAvant.equals(vue.getPointsVieJoueur()),
                        "PV joueur affichés exactement à l'impact " + noms[i]);

                vue.avancerAnimation(900);
                verifier(!vue.isAnimationEnCours(),
                        "animation adverse terminee " + noms[i]);
                verifier(vue.getEtatAnimation().getCombattantActif() == CoteAnimation.AUCUN,
                        "combattant actif remis a zéro " + noms[i]);
                verifier(controleur.getCombat().getNombreTours() == toursAvant + 2,
                        "un seul tour joueur et un seul tour IA " + noms[i]);
                verifierBoutonsActifs(vue);
                verifier(lireBarre(vue, "panneauJoueur", "barrePv")
                                == controleur.getApercu().getJoueur().getPourcentageVie(),
                        "barre PV joueur synchronisee " + noms[i]);
            } finally {
                fenetre[0].dispose();
            }
        }
    }

    /** Vérifie la posture défensive de l'IA, sans modifier la règle de défense. */
    private static void testReponseEnnemieDefense() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Hero-Defense-Ennemie");
        etat.setPersonnage(heros);
        Mage adversaire = new Mage("Defenseur-Ennemi");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 221, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            String pvAvant = vue.getPointsVieJoueur();
            vue.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(360);
            vue.avancerAnimation(620);
            EtatAnimation garde = vue.getEtatAnimation();
            verifier(garde.getCombattantActif() == CoteAnimation.ADVERSAIRE,
                    "adversaire anime pendant sa defense");
            verifier(garde.getActionAdversaire() == ActionCombat.DEFENDRE,
                    "defense adverse reelle identifiee");
            verifier(garde.getStyleDefenseAdversaire() == StyleDefense.MAGE,
                    "style de defense deduit de la classe Mage");
            verifier(garde.getGardeAdversaire() > 0 && garde.getAuraAdversaire() > 0,
                    "posture et aura de protection affichees");
            verifier(garde.getFlashJoueur() == 0 && pvAvant.equals(vue.getPointsVieJoueur()),
                    "aucun impact ni degat pendant la defense adverse");

            vue.avancerAnimation(740);
            verifier(vue.getEtatAnimation().isImpactEnnemiEffectue(),
                    "publication de la defense a l'instant de garde adverse");
            verifier(vue.getJournal().contains(adversaire.getNom() + " se defend"),
                    "defense adverse journalisee sans recalcul");
            verifier(heros.getPointsVie() > 0 && pvAvant.equals(vue.getPointsVieJoueur()),
                    "PV joueur intacts apres une defense adverse");
            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "sequence de defense adverse terminee");
            verifierBoutonsActifs(vue);
            verifier(controleur.getCombat().getNombreTours() == 2,
                    "deux tours seulement pour la defense animee");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie que chaque compétence signature adverse produit son effet propre. */
    private static void testReponseEnnemieSpeciales() {
        StyleSpecial[] attendus = {StyleSpecial.COUP_PUISSANT, StyleSpecial.BOULE_DE_FEU,
            StyleSpecial.TIR_MULTIPLE, StyleSpecial.SOIN_SACRE};
        for (int i = 0; i < attendus.length; i++) {
            GameState etat = new GameState();
            Guerrier heros = new Guerrier("Hero-Special-" + i);
            etat.setPersonnage(heros);
            Personnage adversaire;
            if (i == 0) {
                adversaire = new Guerrier("Special-G-" + i);
            } else if (i == 1) {
                adversaire = new Mage("Special-M-" + i);
            } else if (i == 2) {
                adversaire = new Archer("Special-A-" + i);
            } else {
                adversaire = new Paladin("Special-P-" + i);
                adversaire.subirDegats(12, true);
            }
            Competence speciale = adversaire.getCompetenceSpeciale();
            verifier(speciale != null, "competence signature reelle disponible " + i);
            boolean soin = speciale.estSoin();
            verifier(soin == (i == 3), "type de competence detecte depuis le modele " + i);

            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVueAnimee(etat, adversaire,
                    new SelecteurFixe(ActionCombat.COMPETENCE_SPECIALE, speciale),
                    300 + i, fenetre);
            try {
                ControleurCombat controleur = vue.getControleur();
                String pvJoueurAvant = vue.getPointsVieJoueur();
                String pvAdversaireAvant = vue.getPointsVieAdversaire();
                vue.getBoutonDefendre().doClick();
                ((Timer) lireChamp(vue, "timerAnimation")).stop();

                vue.avancerAnimation(620);
                EtatAnimation preparation = vue.getEtatAnimation();
                verifier(preparation.getActionAdversaire()
                                == ActionCombat.COMPETENCE_SPECIALE,
                        "competence adverse reelle identifiee " + i);
                verifier(preparation.getStyleSpecial() == attendus[i],
                        "effet specifique selectionne " + i);
                verifier(lireEffetSprite(vue, "preparationEnnemi") > 0,
                        "preparation de la competence animee " + i);

                vue.avancerAnimation(740);
                EtatAnimation impact = vue.getEtatAnimation();
                if (soin) {
                    verifier(impact.getSoinAdversaire() > 0
                                    && impact.getFlashJoueur() == 0,
                            "Soin sacre : aura de soin sans impact sur le joueur");
                    verifier(!pvAdversaireAvant.equals(vue.getPointsVieAdversaire()),
                            "soin reel affiche a l'impact");
                    verifier(pvJoueurAvant.equals(vue.getPointsVieJoueur()),
                            "aucun degat joueur pendant un soin adverse");
                } else {
                    verifier(impact.getFlashJoueur() > 0
                                    && impact.getExplosionAdversaire() > 0,
                            "competence offensive : impact sur le joueur " + i);
                    verifier(controleur.getJoueur().getPointsVie() > 0,
                            "competence adverse jouee par le moteur " + i);
                }
                vue.avancerAnimation(900);
                verifier(!vue.isAnimationEnCours(), "special adverse animee jusqu'au bout " + i);
                verifier(lireEffetSprite(vue, "soinEnnemi") == 0,
                        "aura de soin retiree en fin de sequence " + i);
                verifierBoutonsActifs(vue);
            } finally {
                fenetre[0].dispose();
            }
        }
    }

    /** Vérifie le recul/flash du joueur et la publication différée des PV. */
    private static void testReactionJoueurEtSynchronisationPv() {
        GameState etat = new GameState();
        Mage heros = new Mage("Hero-Reaction");
        etat.setPersonnage(heros);
        Guerrier adversaire = new Guerrier("Frappeur-Reaction");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 401, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            String pvAvant = vue.getPointsVieJoueur();
            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(360);
            verifier(heros.getPointsVie() < heros.getPointsVieMax(),
                    "degats deja calcules par le moteur avant l'affichage");
            verifier(pvAvant.equals(vue.getPointsVieJoueur()),
                    "texte PV patient jusqu'a l'impact visuel");
            verifier(vue.getEtatAnimation().getFlashJoueur() == 0,
                    "aucune reaction joueur avant l'impact");

            vue.avancerAnimation(740);
            EtatAnimation impact = vue.getEtatAnimation();
            verifier(impact.getReculeJoueurImpact() > 0, "recul joueur visible");
            verifier(impact.getFlashJoueur() > 0, "flash d'impact joueur visible");
            verifier(impact.isClignotementJoueur(), "clignotement joueur visible");
            verifier(lireEffetSprite(vue, "reculeJoueurImpact") > 0,
                    "scene applique le recul joueur");
            verifier(controleur.getApercu().getJoueur().getPointsVie()
                            .equals(vue.getPointsVieJoueur()),
                    "affichage PV identique au modele a l'impact");

            vue.avancerAnimation(900);
            verifier(lireEffetSprite(vue, "reculeJoueurImpact") == 0,
                    "recul joueur restaure");
            verifier(lireEffetSprite(vue, "flashJoueur") == 0, "flash joueur eteint");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie qu'aucun tick ni double clic ne rejoue la réponse de l'IA. */
    private static void testReponseEnnemieSansDoubleAction() {
        GameState etat = new GameState();
        Archer heros = new Archer("Hero-AntiDouble");
        etat.setPersonnage(heros);
        Mage adversaire = new Mage("Adversaire-AntiDouble");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 455, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerAnimation(740);

            int tours = controleur.getCombat().getNombreTours();
            int pvJoueur = heros.getPointsVie();
            String journal = vue.getJournal();
            verifierBoutonsBloques(vue);

            vue.avancerAnimation(360);
            vue.avancerAnimation(620);
            vue.avancerAnimation(500);
            vue.getBoutonAttaquer().doClick();
            vue.getBoutonCompetence().doClick();
            vue.getBoutonDefendre().doClick();

            verifier(controleur.getCombat().getNombreTours() == tours,
                    "aucun tour supplémentaire pendant la reponse animee");
            verifier(heros.getPointsVie() == pvJoueur,
                    "aucun degat recalcule par l'animation");
            verifier(journal.equals(vue.getJournal()),
                    "aucune ligne de journal dupliquee");
            verifier(compterOccurrences(vue.getJournal(),
                    adversaire.getNom() + " attaque ") == 1,
                    "une seule attaque adverse dans le journal");

            vue.avancerAnimation(900);
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie la défaite : banner immédiat, PV révélés à l'impact adverse. */
    private static void testDefaiteAuImpactEnnemi() {
        GameState etat = new GameState();
        Archer fragile = new Archer("Fragile-Impact");
        fragile.subirDegats(fragile.getPointsVieMax() - 1, true);
        etat.setPersonnage(fragile);
        Guerrier adversaire = new Guerrier("Vainqueur-Impact");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 512, fenetre);
        try {
            ControleurCombat controleur = vue.getControleur();
            String pvAvant = vue.getPointsVieJoueur();
            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(360);
            verifier(controleur.getCombat().estTermine(), "defaite decidée par le moteur");
            verifier(vue.getResultat().contains("Défaite"),
                    "banniere de defaite affichee des le coup joue");
            verifier(pvAvant.equals(vue.getPointsVieJoueur()),
                    "PV joueur encore affiches avant l'impact adverse");

            vue.avancerAnimation(740);
            verifier(!pvAvant.equals(vue.getPointsVieJoueur()),
                    "PV joueur mis a jour a l'impact adverse");
            verifier(vue.getJournal().contains(adversaire.getNom() + " attaque "),
                    "coup fatal journalise a l'impact");
            vue.avancerAnimation(900);
            verifierActionsBloqueesApresCombat(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie que les deux personnages respirent simultanément dans la scène. */
    private static void testIdleJoueurEtAdversaire() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Hero-Idle");
        etat.setPersonnage(heros);
        Mage adversaire = new Mage("Adversaire-Idle");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 601, fenetre);
        try {
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            Component scene = (Component) lireChamp(vue, "scene");
            BufferedImage avant = capturerScene(scene);
            EtatIdle joueurInitial = vue.getEtatAnimation().getIdleJoueur();
            EtatIdle adversaireInitial = vue.getEtatAnimation().getIdleAdversaire();
            verifier(joueurInitial.isActif() && adversaireInitial.isActif(),
                    "les deux Idle sont actifs au repos");
            verifier(vue.getEtatAnimation().isIdleJoueurActif()
                            && vue.getEtatAnimation().isIdleAdversaireActif(),
                    "les deux états d'attente sont exposés");

            vue.avancerIdle(240);
            EtatIdle joueur = vue.getEtatAnimation().getIdleJoueur();
            EtatIdle idleAdversaire = vue.getEtatAnimation().getIdleAdversaire();
            verifier(Math.abs(joueur.getRespiration() - joueurInitial.getRespiration()) > 0.1,
                    "respiration du joueur visible");
            verifier(Math.abs(joueur.getMouvementCorps()) > 0.1
                            && Math.abs(joueur.getMouvementArme()) > 0.1,
                    "corps et arme du joueur animés");
            verifier(Math.abs(idleAdversaire.getRespiration()
                            - adversaireInitial.getRespiration()) > 0.05,
                    "respiration de l'adversaire visible");
            verifier(Math.abs(idleAdversaire.getMouvementCorps()) > 0.1
                            && Math.abs(idleAdversaire.getMouvementArme()) > 0.1,
                    "corps et élément de l'adversaire animés");
            verifier(Math.abs(joueur.getRespiration()
                            - idleAdversaire.getRespiration()) > 0.05,
                    "les deux Idle ont des phases indépendantes");
            verifier(lireEffetSprite(vue, "respirationIdleJoueur")
                            == joueur.getRespiration(),
                    "la scène reçoit la respiration du joueur");
            verifier(lireEffetSprite(vue, "mouvementArmeIdleAdversaire")
                            == idleAdversaire.getMouvementArme(),
                    "la scène reçoit le mouvement adverse");
            verifier(compterPixelsDifferents(avant, capturerScene(scene)) > 0,
                    "l'animation d'attente modifie réellement la fenêtre GUI");
            verifier(!vue.isAnimationEnCours(), "l'attente n'est pas une action de combat");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie la suspension du joueur pendant son attaque, puis sa reprise. */
    private static void testIdleSuspenduPendantAttaqueEtReprise() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Hero-Idle-Attaque");
        etat.setPersonnage(heros);
        Archer adversaire = new Archer("Adversaire-Idle-Attaque");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 602, fenetre);
        try {
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerIdle(120);
            vue.getBoutonAttaquer().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            EtatIdle joueurSuspendu = vue.getEtatAnimation().getIdleJoueur();
            EtatIdle adversePendantJoueur = vue.getEtatAnimation().getIdleAdversaire();
            verifier(!joueurSuspendu.isActif()
                            && joueurSuspendu.getRespiration() == 0
                            && joueurSuspendu.getMouvementArme() == 0,
                    "Idle du joueur suspendu pendant son attaque");
            verifier(adversePendantJoueur.isActif(),
                    "l'adversaire reste animé pendant l'attaque joueur");
            long tempsJoueur = joueurSuspendu.getTemps();
            long tempsAdversaire = adversePendantJoueur.getTemps();

            vue.avancerIdle(120);
            verifier(vue.getEtatAnimation().getIdleJoueur().getTemps() == tempsJoueur,
                    "l'horloge Idle du joueur est gelée");
            verifier(vue.getEtatAnimation().getIdleAdversaire().getTemps()
                            == tempsAdversaire + 120,
                    "l'horloge Idle adverse continue seule");
            verifier(lireEffetSprite(vue, "respirationIdleJoueur") == 0,
                    "le sprite joueur reste au repos pendant l'action");

            vue.avancerAnimation(560);
            EtatIdle joueurRepris = vue.getEtatAnimation().getIdleJoueur();
            EtatIdle adverseSuspendu = vue.getEtatAnimation().getIdleAdversaire();
            verifier(joueurRepris.isActif() && !adverseSuspendu.isActif(),
                    "les rôles d'Idle basculent quand l'adversaire riposte");
            long tempsReprise = joueurRepris.getTemps();
            vue.avancerIdle(120);
            verifier(vue.getEtatAnimation().getIdleJoueur().getTemps()
                            == tempsReprise + 120,
                    "le joueur reprend exactement là où il s'était arrêté");
            verifier(vue.getEtatAnimation().getIdleAdversaire().getTemps()
                            == tempsAdversaire + 120,
                    "l'horloge adverse reste gelée pendant sa frappe");

            vue.avancerAnimation(900);
            vue.avancerIdle(120);
            verifier(vue.getEtatAnimation().isIdleJoueurActif()
                            && vue.getEtatAnimation().isIdleAdversaireActif(),
                    "les deux Idle reprennent après la séquence");
            verifier(!vue.isAnimationEnCours(), "action terminée après la reprise");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie que l'Idle adverse est bien suspendu pendant son propre tour. */
    private static void testIdleAdversaireSuspenduPendantReponse() {
        GameState etat = new GameState();
        Mage heros = new Mage("Hero-Idle-Adverse");
        etat.setPersonnage(heros);
        Guerrier adversaire = new Guerrier("Attaquant-Idle");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 603, fenetre);
        try {
            ((Timer) lireChamp(vue, "timerAnimation")).stop();
            vue.avancerIdle(180);
            vue.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vue, "timerAnimation")).stop();

            vue.avancerAnimation(620);
            EtatAnimation etatReponse = vue.getEtatAnimation();
            verifier(etatReponse.getActionAdversaire() == ActionCombat.ATTAQUER,
                    "réponse adverse réellement jouée");
            verifier(!etatReponse.isIdleAdversaireActif(),
                    "Idle adverse suspendu pendant son attaque");
            verifier(etatReponse.isIdleJoueurActif(),
                    "le joueur attend animation pendant la riposte");
            verifier(lireEffetSprite(vue, "respirationIdleAdversaire") == 0
                            && lireEffetSprite(vue, "mouvementArmeIdleAdversaire") == 0,
                    "effets d'attente adverse effacés pendant la frappe");
            vue.avancerAnimation(900);
            vue.avancerIdle(60);
            verifier(vue.getEtatAnimation().isIdleAdversaireActif(),
                    "Idle adverse restauré après son attaque");
        } finally {
            fenetre[0].dispose();
        }
    }

    /** Vérifie la cohabitation de l'Idle avec la défense et les spéciales. */
    private static void testIdleCompatibiliteDefenseEtSpeciales() {
        GameState etatDefense = new GameState();
        Mage herosDefense = new Mage("Hero-Idle-Defense");
        etatDefense.setPersonnage(herosDefense);
        Guerrier adversaireDefense = new Guerrier("Adversaire-Idle-Defense");
        JFrame[] fenetreDefense = new JFrame[1];
        CombatPanel vueDefense = preparerVueAnimee(etatDefense, adversaireDefense,
                new SelecteurFixe(ActionCombat.ATTAQUER), 604, fenetreDefense);
        try {
            ((Timer) lireChamp(vueDefense, "timerAnimation")).stop();
            vueDefense.getBoutonDefendre().doClick();
            ((Timer) lireChamp(vueDefense, "timerAnimation")).stop();
            vueDefense.avancerAnimation(120);
            vueDefense.avancerIdle(60);
            verifier(!vueDefense.getEtatAnimation().isIdleJoueurActif()
                            && vueDefense.getEtatAnimation().isIdleAdversaireActif(),
                    "la défense ne suspend que le joueur");
            verifier(vueDefense.getEtatAnimation().getStyleDefense() == StyleDefense.MAGE,
                    "animation de défense existante préservée");
            vueDefense.avancerAnimation(620);
            vueDefense.avancerIdle(60);
            verifier(vueDefense.getEtatAnimation().isIdleJoueurActif()
                            && !vueDefense.getEtatAnimation().isIdleAdversaireActif(),
                    "reprise joueur pendant la riposte après défense");
            vueDefense.avancerAnimation(900);
            vueDefense.avancerIdle(60);
            verifier(vueDefense.getEtatAnimation().isIdleJoueurActif()
                            && vueDefense.getEtatAnimation().isIdleAdversaireActif(),
                    "les deux Idle reprennent après la défense");
        } finally {
            fenetreDefense[0].dispose();
        }

        GameState etatSpecial = new GameState();
        Mage herosSpecial = new Mage("Hero-Idle-Special");
        etatSpecial.setPersonnage(herosSpecial);
        Archer adversaireSpecial = new Archer("Adversaire-Idle-Special");
        Competence speciale = adversaireSpecial.getCompetenceSpeciale();
        JFrame[] fenetreSpecial = new JFrame[1];
        CombatPanel vueSpecial = preparerVueAnimee(etatSpecial, adversaireSpecial,
                new SelecteurFixe(ActionCombat.COMPETENCE_SPECIALE, speciale), 605,
                fenetreSpecial);
        try {
            ((Timer) lireChamp(vueSpecial, "timerAnimation")).stop();
            vueSpecial.getBoutonCompetence().doClick();
            ((Timer) lireChamp(vueSpecial, "timerAnimation")).stop();
            verifier(!vueSpecial.getEtatAnimation().isIdleJoueurActif()
                            && vueSpecial.getEtatAnimation().isIdleAdversaireActif(),
                    "la compétence joueur suspend son Idle");
            vueSpecial.avancerAnimation(620);
            vueSpecial.avancerIdle(60);
            verifier(vueSpecial.getEtatAnimation().getStyleSpecial()
                            == StyleSpecial.TIR_MULTIPLE,
                    "spéciale adverse existante préservée");
            verifier(vueSpecial.getEtatAnimation().isIdleJoueurActif()
                            && !vueSpecial.getEtatAnimation().isIdleAdversaireActif(),
                    "spéciale adverse suspend uniquement son propre Idle");
            vueSpecial.avancerAnimation(900);
            vueSpecial.avancerIdle(60);
            verifier(vueSpecial.getEtatAnimation().isIdleAdversaireActif(),
                    "Idle adverse repris après la spéciale");
        } finally {
            fenetreSpecial[0].dispose();
        }
    }

    /** Vérifie l'horloge Swing unique et l'absence de régression d'attaque. */
    private static void testIdleHorlogeUniqueEtNonRegression() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Hero-Horloge-Uniq");
        etat.setPersonnage(heros);
        Archer cible = new Archer("Cible-Horloge-Uniq");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVueAnimee(etat, cible,
                new SelecteurFixe(ActionCombat.DEFENDRE), 606, fenetre);
        try {
            Timer timer = (Timer) lireChamp(vue, "timerAnimation");
            timer.stop();
            int champsTimer = 0;
            for (Field champ : CombatPanel.class.getDeclaredFields()) {
                if (Timer.class.equals(champ.getType())) {
                    champsTimer++;
                }
            }
            verifier(champsTimer == 1, "un seul champ Timer Swing dans la vue");
            verifier(timer != null, "horloge d'attente installée dès l'affichage");

            int toursAvant = vue.getControleur().getCombat().getNombreTours();
            int pvAvant = cible.getPointsVie();
            vue.getBoutonAttaquer().doClick();
            Timer apresClic = (Timer) lireChamp(vue, "timerAnimation");
            verifier(apresClic == timer, "le même Timer sert pour l'attaque");
            apresClic.stop();

            vue.avancerAnimation(360);
            verifier(cible.getPointsVie() < pvAvant, "dégâts d'attaque non régressés");
            verifier(vue.getControleur().getCombat().getNombreTours() == toursAvant + 2,
                    "alternance des tours non régressée");
            EtatAnimation impact = vue.getEtatAnimation();
            verifier(impact.isImpactEffectue() && impact.getFlash() > 0,
                    "impact visuel joueur conservé");
            verifier(!impact.isIdleJoueurActif() && impact.isIdleAdversaireActif(),
                    "Idle suspendu uniquement pour le joueur pendant l'impact");

            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation d'attaque terminée");
            verifier((Timer) lireChamp(vue, "timerAnimation") == timer,
                    "aucun Timer concurrent créé après l'action");
            vue.avancerIdle(180);
            verifier(vue.getEtatAnimation().isIdleJoueurActif()
                            && vue.getEtatAnimation().isIdleAdversaireActif(),
                    "l'horloge unique relance les deux Idle");
            verifierBoutonsActifs(vue);
        } finally {
            fenetre[0].dispose();
        }
    }

    private static BufferedImage capturerScene(Component composant) {
        BufferedImage image = new BufferedImage(composant.getWidth(), composant.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        composant.paint(g);
        g.dispose();
        return image;
    }

    private static int compterPixelsDifferents(BufferedImage avant, BufferedImage apres) {
        int total = 0;
        for (int y = 0; y < avant.getHeight(); y += 3) {
            for (int x = 0; x < avant.getWidth(); x += 3) {
                if (avant.getRGB(x, y) != apres.getRGB(x, y)) {
                    total++;
                }
            }
        }
        return total;
    }

    private static CombatPanel preparerVueAnimee(GameState etat, Personnage adversaire,
                                                 SelecteurAction ia, int graine,
                                                 JFrame[] fenetre) {
        ControleurCombat controleur = new ControleurCombat(etat, adversaire, ia,
                new Hasard(graine), null);
        CombatPanel vue = new CombatPanel(controleur);
        JFrame frame = new JFrame("Animation du combat");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.add(vue);
        frame.setSize(1160, 740);
        frame.setVisible(true);
        frame.doLayout();
        frame.validate();
        fenetre[0] = frame;
        verifier(vue.isShowing(), "vue de combat affichee pour l'animation");
        return vue;
    }

    private static void verifierBoutonsBloques(CombatPanel vue) {
        verifier(!vue.getBoutonAttaquer().isEnabled(), "Attaquer desactive pendant l'animation");
        verifier(!vue.getBoutonDefendre().isEnabled(), "Defendre desactive pendant l'animation");
        verifier(!vue.getBoutonCompetence().isEnabled(),
                "Competence desactivee pendant l'animation");
        verifier(!vue.getBoutonSoigner().isEnabled(), "Soigner desactive pendant l'animation");
        verifier(!vue.getBoutonRetour().isEnabled(), "Retour desactive pendant l'animation");
    }

    private static void verifierBoutonsActifs(CombatPanel vue) {
        verifier(vue.getBoutonAttaquer().isEnabled(), "Attaquer reactif apres l'animation");
        verifier(vue.getBoutonDefendre().isEnabled(), "Defendre reactif apres l'animation");
        verifier(vue.getBoutonRetour().isEnabled(), "Retour reactif apres l'animation");
    }

    private static void verifierActionsBloqueesApresCombat(CombatPanel vue) {
        verifier(!vue.getBoutonAttaquer().isEnabled(), "Attaquer bloque apres la fin");
        verifier(!vue.getBoutonDefendre().isEnabled(), "Defendre bloque apres la fin");
        verifier(!vue.getBoutonCompetence().isEnabled(), "Competence bloquee apres la fin");
        verifier(!vue.getBoutonSoigner().isEnabled(), "Soigner bloque apres la fin");
        verifier(vue.getBoutonRetour().isEnabled(), "Retour au menu toujours disponible");
    }

    private static double lireAvanceeSprite(CombatPanel vue) {
        return ((Number) lireChamp(lireChamp(vue, "scene"), "avanceeJoueur")).doubleValue();
    }

    private static double lireReculSprite(CombatPanel vue) {
        return ((Number) lireChamp(lireChamp(vue, "scene"), "reculAdversaire")).doubleValue();
    }

    private static double lireReculJoueurSprite(CombatPanel vue) {
        return ((Number) lireChamp(lireChamp(vue, "scene"), "reculeJoueur")).doubleValue();
    }

    private static double lireGardeSprite(CombatPanel vue) {
        return ((Number) lireChamp(lireChamp(vue, "scene"), "gardeJoueur")).doubleValue();
    }

    private static double lireEffetSprite(CombatPanel vue, String champ) {
        return ((Number) lireChamp(lireChamp(vue, "scene"), champ)).doubleValue();
    }

    /** Compte les pixels d'une teinte caractéristique dans la moitié gauche. */
    private static int compterCouleur(Component composant, String teinte) {
        return compterCouleurEntre(composant, teinte, 0, composant.getWidth() / 2);
    }

    /** Compte une teinte sur une zone horizontale donnée, projectile inclus. */
    private static int compterCouleurDans(Component composant, String teinte,
                                          int debut, int fin) {
        return compterCouleurEntre(composant, teinte, debut, fin);
    }

    private static int compterCouleurEntre(Component composant, String teinte,
                                           int debut, int fin) {
        BufferedImage capture = new BufferedImage(composant.getWidth(), composant.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = capture.createGraphics();
        composant.paint(g);
        g.dispose();
        int total = 0;
        int xMin = Math.max(0, debut);
        int xMax = Math.min(capture.getWidth(), fin);
        for (int y = 0; y < capture.getHeight(); y += 2) {
            for (int x = xMin; x < xMax; x += 2) {
                int rgb = capture.getRGB(x, y);
                if (((rgb >>> 24) & 0xFF) < 70) {
                    continue;
                }
                int r = (rgb >>> 16) & 0xFF;
                int vert = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                boolean correspond;
                if ("violet".equals(teinte)) {
                    correspond = b > 170 && r > 110 && r < 245 && vert < 175 && b > vert + 40;
                } else if ("metal".equals(teinte)) {
                    correspond = r > 225 && vert > 215 && b > 175 && r >= b;
                } else if ("or".equals(teinte)) {
                    correspond = r > 220 && vert > 180 && b < 175 && r > b + 55;
                } else if ("sillage".equals(teinte)) {
                    correspond = vert > 220 && b > 190 && r < 210 && vert > r + 25;
                } else {
                    correspond = false;
                }
                if (correspond) {
                    total += 4;
                }
            }
        }
        return total;
    }

    /** Compte les pixels bleus ou dorés de l'aura dans la moitié gauche. */
    private static int compterAura(Component composant) {
        BufferedImage capture = new BufferedImage(composant.getWidth(), composant.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = capture.createGraphics();
        composant.paint(g);
        g.dispose();
        int total = 0;
        for (int y = 0; y < capture.getHeight(); y += 2) {
            for (int x = 0; x < capture.getWidth() / 2; x += 2) {
                int rgb = capture.getRGB(x, y);
                if (((rgb >>> 24) & 0xFF) < 70) {
                    continue;
                }
                int r = (rgb >>> 16) & 0xFF;
                int vert = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                boolean bleu = b > 190 && vert > 160 && r < 210 && b > r + 30;
                boolean dore = r > 220 && vert > 190 && b < 190 && r > b + 50;
                if (bleu || dore) {
                    total += 4;
                }
            }
        }
        return total;
    }

    private static int lireBarre(CombatPanel vue, String panneau, String barre) {
        Object panneauCombattant = lireChamp(vue, panneau);
        return ((JProgressBar) lireChamp(panneauCombattant, barre)).getValue();
    }

    private static int compterOccurrences(String texte, String motif) {
        int total = 0;
        int index = 0;
        while ((index = texte.indexOf(motif, index)) >= 0) {
            total++;
            index += motif.length();
        }
        return total;
    }

    private static int compteAlphaPartiel(BufferedImage image) {
        int total = 0;
        for (int y = 0; y < image.getHeight(); y += 3) {
            for (int x = 0; x < image.getWidth(); x += 3) {
                int a = (image.getRGB(x, y) >>> 24) & 0xFF;
                if (a > 4 && a < 251) {
                    total += 9;
                }
            }
        }
        return total;
    }

    private static boolean memeImage(BufferedImage a, BufferedImage b) {
        if (a == null || b == null || a.getWidth() != b.getWidth()
                || a.getHeight() != b.getHeight()) {
            return false;
        }
        for (int i = 1; i <= 5; i++) {
            int x = i * a.getWidth() / 6;
            int y = i * a.getHeight() / 6;
            if (a.getRGB(x, y) != b.getRGB(x, y)) {
                return false;
            }
        }
        return true;
    }

    private static boolean contientIcone(Container parent) {
        for (Component enfant : parent.getComponents()) {
            if (enfant instanceof JLabel && ((JLabel) enfant).getIcon() != null) {
                return true;
            }
            if (enfant instanceof Container && contientIcone((Container) enfant)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Capture la scène seule et mesure la présence des deux sprites :
     * {nb Joueur, nb Adversaire, x moyen Joueur, x moyen Adversaire,
     * ratio boite Joueur, ratio boite Adversaire, largeur, hauteur}.
     */
    private static double[] mesurerScene(Component composant) {
        BufferedImage capture = new BufferedImage(composant.getWidth(), composant.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = capture.createGraphics();
        composant.paint(g);
        g.dispose();
        int largeur = capture.getWidth();
        int hauteur = capture.getHeight();
        double[] mesure = new double[8];
        mesure[6] = largeur;
        mesure[7] = hauteur;
        int nombreJoueur = 0;
        int nombreAdversaire = 0;
        double sommeJoueur = 0;
        double sommeAdversaire = 0;
        int minXJ = largeur;
        int maxXJ = -1;
        int minYJ = hauteur;
        int maxYJ = -1;
        int minXA = largeur;
        int maxXA = -1;
        int minYA = hauteur;
        int maxYA = -1;
        for (int y = 0; y < hauteur; y += 3) {
            for (int x = 0; x < largeur; x += 3) {
                int alpha = (capture.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha <= 160) {
                    continue;
                }
                if (x < largeur / 3) {
                    nombreJoueur++;
                    sommeJoueur += x;
                    minXJ = Math.min(minXJ, x);
                    maxXJ = Math.max(maxXJ, x);
                    minYJ = Math.min(minYJ, y);
                    maxYJ = Math.max(maxYJ, y);
                } else if (x > 2 * largeur / 3) {
                    nombreAdversaire++;
                    sommeAdversaire += x;
                    minXA = Math.min(minXA, x);
                    maxXA = Math.max(maxXA, x);
                    minYA = Math.min(minYA, y);
                    maxYA = Math.max(maxYA, y);
                }
            }
        }
        mesure[0] = nombreJoueur;
        mesure[1] = nombreAdversaire;
        mesure[2] = nombreJoueur == 0 ? -1 : sommeJoueur / nombreJoueur;
        mesure[3] = nombreAdversaire == 0 ? -1 : sommeAdversaire / nombreAdversaire;
        mesure[4] = maxXJ < 0 || maxYJ < 0 ? 0
                : (double) (maxXJ - minXJ + 1) / (maxYJ - minYJ + 1);
        mesure[5] = maxXA < 0 || maxYA < 0 ? 0
                : (double) (maxXA - minXA + 1) / (maxYA - minYA + 1);
        return mesure;
    }

    private static Object lireChamp(Object objet, String nom) {
        try {
            Field champ = objet.getClass().getDeclaredField(nom);
            champ.setAccessible(true);
            return champ.get(objet);
        } catch (Exception e) {
            throw new AssertionError("champ " + nom + " inaccessible : " + e.getMessage());
        }
    }

    private static BufferedImage lireFond(CombatPanel vue) {
        try {
            Field champ = CombatPanel.class.getDeclaredField("fond");
            champ.setAccessible(true);
            return (BufferedImage) champ.get(vue);
        } catch (Exception e) {
            throw new AssertionError("champ fond inaccessible : " + e.getMessage());
        }
    }

    /** Stratégie déterministe utilisée uniquement par les tests. */
    private static final class SelecteurFixe implements SelecteurAction {

        private final ActionCombat action;
        private final Competence competence;

        SelecteurFixe(ActionCombat action) {
            this(action, null);
        }

        SelecteurFixe(ActionCombat action, Competence competence) {
            this.action = action;
            this.competence = competence;
        }

        @Override
        public ActionCombat choisirAction(Personnage acteur) {
            return action;
        }

        @Override
        public Competence choisirCompetence(Personnage acteur) {
            return competence;
        }
    }

    /** Stratégie d'IA modifiable entre deux actions, pour tester la durée de défense. */
    private static final class SelecteurVariable implements SelecteurAction {

        private ActionCombat action;

        SelecteurVariable(ActionCombat action) {
            this.action = action;
        }

        void setAction(ActionCombat action) {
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
