package test;

import gui.CombatPanel;
import gui.CombatPanel.EtatAnimation;
import gui.CombatPanel.StyleSpecial;
import gui.ControleurCombat;
import gui.GameState;
import interfaces.Magique;
import interfaces.SelecteurAction;
import java.lang.reflect.Field;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.ActionCombat;
import model.Archer;
import model.Competence;
import model.Guerrier;
import model.Mage;
import model.Paladin;
import model.Personnage;
import util.Hasard;

/**
 * Vérifications dédiées aux animations des compétences réelles jouées par le
 * joueur, en complément des suites historiques qui couvrent déjà l'attaque, la
 * défense et les compétences de l'adversaire.
 *
 * <p>Chaque scénario pilote manuellement l'unique {@link Timer} : les effets
 * métier doivent rester invisibles avant l'impact annoncé, puis n'être
 * appliqués qu'une seule fois, exactement au même instant que l'effet visuel.</p>
 */
public final class TestsAnimationsCompetencesJoueur {

    private static int verifications;

    private TestsAnimationsCompetencesJoueur() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS ANIMATIONS COMPETENCES JOUEUR ===");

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
            System.out.println("ECHEC DES ANIMATIONS COMPETENCES JOUEUR : " + erreur[0]);
            System.exit(1);
        }
        System.out.println("=== " + verifications
                + " VERIFICATIONS ANIMATIONS COMPETENCES JOUEUR REUSSIES ===");
        System.out.println("TOUS LES TESTS D'ANIMATION DES COMPETENCES JOUEUR PASSENT");
    }

    private static void executer() {
        testCompetencesSignatureJoueur();
        testSoinSimpleJoueur();
        testCompetencesAdversaire();
        testNonRegressionAttaqueEtDefense();
    }

    /** Les quatre signatures réelles : preparation, impact unique et réponse IA. */
    private static void testCompetencesSignatureJoueur() {
        String[] noms = {"Coup puissant", "Boule de feu", "Tir multiple", "Soin sacré"};
        StyleSpecial[] styles = {StyleSpecial.COUP_PUISSANT, StyleSpecial.BOULE_DE_FEU,
                StyleSpecial.TIR_MULTIPLE, StyleSpecial.SOIN_SACRE};

        for (int i = 0; i < noms.length; i++) {
            GameState etat = new GameState();
            Personnage heros;
            if (i == 0) {
                heros = new Guerrier("Hero-G-" + i);
            } else if (i == 1) {
                heros = new Mage("Hero-M-" + i);
            } else if (i == 2) {
                heros = new Archer("Hero-A-" + i);
            } else {
                Paladin paladin = new Paladin("Hero-P-" + i);
                paladin.subirDegats(20);
                heros = paladin;
            }
            etat.setPersonnage(heros);

            Personnage adversaire = new Guerrier("Adversaire-Skill-" + i);
            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVue(etat, adversaire,
                    new SelecteurFixe(ActionCombat.DEFENDRE), 300 + i, fenetre);
            try {
                Competence signature = heros.getCompetenceSpeciale();
                verifier(signature != null && noms[i].equals(signature.getNom()),
                        "signature réelle disponible " + i);

                int pvJoueurAvant = heros.getPointsVie();
                int pvAdversaireAvant = adversaire.getPointsVie();
                int ressourceAvant = ressource(heros);
                int manaAvant = heros.getMana();
                int toursAvant = vue.getControleur().getCombat().getNombreTours();
                String journalAvant = vue.getJournal();
                String ligneSkill = heros.getNom() + " utilise " + noms[i];

                vue.getBoutonCompetence().doClick();

                verifier(vue.isAnimationEnCours() && vue.isAnimationSpecialJoueur(),
                        "animation dédiée lancée " + i);
                verifierBoutonsBloques(vue);
                verifier(heros.getPointsVie() == pvJoueurAvant
                                && adversaire.getPointsVie() == pvAdversaireAvant
                                && ressource(heros) == ressourceAvant
                                && heros.getMana() == manaAvant,
                        "aucun effet métier au clic " + i);
                verifier(journalAvant.equals(vue.getJournal()),
                        "journal inchangé au clic " + i);
                verifier(vue.getEtatAnimation().getStyleSpecialJoueur() == styles[i],
                        "style visuel déduit de la vraie compétence " + i);
                verifier(noms[i].equals(vue.getEtatAnimation().getNomCompetenceJoueur()),
                        "nom réel de la compétence exposé " + i);

                vue.avancerAnimation(300);
                EtatAnimation preparation = vue.getEtatAnimation();
                verifier(preparation.getPreparationSpecialJoueur() > 0,
                        "préparation visible avant l'impact " + i);
                verifier(preparation.getAuraSpecialJoueur() > 0,
                        "aura de préparation visible " + i);
                if (styles[i] == StyleSpecial.COUP_PUISSANT) {
                    verifier(preparation.getAvanceeSpecialJoueur() > 0,
                            "charge d'épée visible " + i);
                }
                if (styles[i] == StyleSpecial.BOULE_DE_FEU
                        || styles[i] == StyleSpecial.TIR_MULTIPLE) {
                    verifier(preparation.isProjectileSpecialJoueurActif(),
                            "projectile en vol avant l'impact " + i);
                }
                verifier(heros.getPointsVie() == pvJoueurAvant
                                && adversaire.getPointsVie() == pvAdversaireAvant
                                && ressource(heros) == ressourceAvant,
                        "rien n'est calculé pendant la préparation " + i);

                vue.avancerAnimation(360);
                EtatAnimation impact = vue.getEtatAnimation();
                verifier(impact.isImpactEffectue(), "impact symbolique à 360 ms " + i);
                verifier(vue.getJournal().contains(ligneSkill),
                        "compétence journalisée à l'impact " + i);
                verifier(compterOccurrences(vue.getJournal(), ligneSkill) == 1,
                        "compétence journalisée une seule fois " + i);
                verifier(vue.getControleur().getCombat().getNombreTours() == toursAvant + 2,
                        "tour joueur puis réponse IA consommés une seule fois " + i);
                // L'endurance est régénérée en fin de tour par le moteur : le
                // signe stable de la consommation est donc le mana, commun aux
                // quatre signatures, et la foi pour le Paladin.
                verifier(heros.getMana() < manaAvant,
                        "mana de la compétence consommé " + i);

                if (i == 3) {
                    verifier(heros.getPointsVie() > pvJoueurAvant,
                            "Soin sacré rend ses PV au Paladin");
                    verifier(ressource(heros) < ressourceAvant,
                            "Soin sacré consomme la foi prévue");
                    verifier(adversaire.getPointsVie() == pvAdversaireAvant,
                            "Soin sacré ne blesse pas l'adversaire");
                } else {
                    verifier(adversaire.getPointsVie() < pvAdversaireAvant,
                            "dégâts infligés à l'impact " + i);
                }

                vue.avancerAnimation(420);
                EtatAnimation contact = vue.getEtatAnimation();
                if (i == 3) {
                    verifier(contact.getSoinJoueur() > 0,
                            "colonne lumineuse du soin visible " + i);
                    verifier(contact.getAuraSpecialJoueur() > 0,
                            "aura sacrée visible pendant le soin " + i);
                } else {
                    verifier(contact.getExplosionSpecialJoueur() > 0,
                            "explosion visible après l'impact " + i);
                    verifier(contact.getReculAdversaireSpecial() > 0,
                            "adversaire repoussé par la compétence " + i);
                    verifier(contact.getFlashAdversaireSpecial() > 0,
                            "flash d'impact sur l'adversaire " + i);
                }

                vue.avancerAnimation(360);
                vue.getBoutonCompetence().doClick();
                verifier(compterOccurrences(vue.getJournal(), ligneSkill) == 1,
                        "double clic sans seconde compétence " + i);
                verifier(vue.getControleur().getCombat().getNombreTours() == toursAvant + 2,
                        "double clic sans tour supplémentaire " + i);

                verifier(!vue.getJournal().contains(adversaire.getNom() + " se defend"),
                        "réponse IA masquée avant son impact " + i);
                vue.avancerAnimation(620);
                verifier(!vue.getJournal().contains(adversaire.getNom() + " se defend"),
                        "réponse IA toujours masquée avant 740 ms " + i);
                vue.avancerAnimation(740);
                verifier(vue.getJournal().contains(adversaire.getNom() + " se defend"),
                        "réponse IA révélée à son impact " + i);

                vue.avancerAnimation(900);
                verifier(!vue.isAnimationEnCours() && !vue.isAnimationSpecialJoueur(),
                        "séquence terminée " + i);
                verifier(vue.getEtatAnimation().getStyleSpecialJoueur() == StyleSpecial.AUCUN,
                        "style joueur remis à zéro " + i);
                verifierBoutonsActifs(vue);
            } finally {
                if (fenetre[0] != null) {
                    fenetre[0].dispose();
                }
            }
        }
    }

    /** Le bouton « Se soigner » garde son journal historique et l'aura sacrée. */
    private static void testSoinSimpleJoueur() {
        GameState etat = new GameState();
        Paladin paladin = new Paladin("Hero-Soin-Simple");
        paladin.subirDegats(20);
        etat.setPersonnage(paladin);

        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVue(etat, new Guerrier("Adversaire-Soin"),
                new SelecteurFixe(ActionCombat.DEFENDRE), 350, fenetre);
        try {
            int pvAvant = paladin.getPointsVie();
            int foiAvant = paladin.getFoi();
            int toursAvant = vue.getControleur().getCombat().getNombreTours();

            vue.getBoutonSoigner().doClick();

            verifier(vue.isAnimationEnCours() && vue.isAnimationSpecialJoueur(),
                    "animation dédiée au soin simple lancée");
            verifier(vue.getEtatAnimation().getStyleSpecialJoueur() == StyleSpecial.SOIN_SACRE,
                    "soin simple représenté par l'effet sacré");
            verifier(paladin.getPointsVie() == pvAvant && paladin.getFoi() == foiAvant,
                    "soin simple différé jusqu'à l'impact");
            verifier(!vue.getJournal().contains("se soigne de"),
                    "journal du soin inchangé au clic");

            vue.avancerAnimation(360);
            verifier(vue.getJournal().contains(paladin.getNom() + " se soigne de "),
                    "journal historique du soin respecté");
            verifier(!vue.getJournal().contains("utilise Priere de soin"),
                    "le soin simple n'invente pas une compétence nommée");
            verifier(paladin.getPointsVie() > pvAvant && paladin.getFoi() < foiAvant,
                    "soin et foi appliqués une seule fois");
            verifier(vue.getControleur().getCombat().getNombreTours() == toursAvant + 2,
                    "soin simple consomme un tour joueur et un tour IA");
            verifier(compterOccurrences(vue.getJournal(),
                    paladin.getNom() + " se soigne de ") == 1,
                    "soin simple journalisé une seule fois");

            vue.avancerAnimation(740);
            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation du soin simple terminée");
        } finally {
            if (fenetre[0] != null) {
                fenetre[0].dispose();
            }
        }
    }

    /** Les quatre compétences adversaires restent animées par la même horloge. */
    private static void testCompetencesAdversaire() {
        String[] noms = {"Coup puissant", "Boule de feu", "Tir multiple", "Soin sacré"};
        StyleSpecial[] styles = {StyleSpecial.COUP_PUISSANT, StyleSpecial.BOULE_DE_FEU,
                StyleSpecial.TIR_MULTIPLE, StyleSpecial.SOIN_SACRE};

        for (int i = 0; i < noms.length; i++) {
            GameState etat = new GameState();
            etat.setPersonnage(new Guerrier("Hero-Contre-IA-" + i));
            Personnage adversaire;
            if (i == 0) {
                adversaire = new Guerrier("IA-G-" + i);
            } else if (i == 1) {
                adversaire = new Mage("IA-M-" + i);
            } else if (i == 2) {
                adversaire = new Archer("IA-A-" + i);
            } else {
                Paladin paladinIA = new Paladin("IA-P-" + i);
                paladinIA.subirDegats(15);
                adversaire = paladinIA;
            }
            Competence speciale = adversaire.getCompetenceSpeciale();
            verifier(speciale != null && noms[i].equals(speciale.getNom()),
                    "signature adverse réelle " + i);

            JFrame[] fenetre = new JFrame[1];
            CombatPanel vue = preparerVue(etat, adversaire,
                    new SelecteurFixe(ActionCombat.COMPETENCE_SPECIALE, speciale),
                    400 + i, fenetre);
            try {
                vue.getBoutonAttaquer().doClick();
                vue.avancerAnimation(360);
                vue.avancerAnimation(620);
                verifier(vue.getEtatAnimation().getStyleSpecial() == styles[i],
                        "effet adverse déduit de la classe et de la compétence " + i);
                verifier(!vue.getJournal().contains(adversaire.getNom() + " utilise " + noms[i]),
                        "compétence adverse masquée avant l'impact " + i);

                vue.avancerAnimation(740);
                String ligneIA = adversaire.getNom() + " utilise " + noms[i];
                verifier(vue.getJournal().contains(ligneIA),
                        "compétence adverse journalisée à l'impact " + i);
                verifier(compterOccurrences(vue.getJournal(), ligneIA) == 1,
                        "compétence adverse journalisée une seule fois " + i);

                vue.avancerAnimation(900);
                verifier(!vue.isAnimationEnCours(), "sequence adverse terminée " + i);
            } finally {
                if (fenetre[0] != null) {
                    fenetre[0].dispose();
                }
            }
        }
    }

    /** L'attaque et la défense normales gardent leurs instants historiques. */
    private static void testNonRegressionAttaqueEtDefense() {
        testAttaqueNormaleInchangee();
        testDefenseNormaleInchangee();
    }

    private static void testAttaqueNormaleInchangee() {
        GameState etat = new GameState();
        Guerrier heros = new Guerrier("Hero-Reg-Attaque");
        etat.setPersonnage(heros);
        Personnage adversaire = new Archer("Cible-Reg-Attaque");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVue(etat, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE), 500, fenetre);
        try {
            int pvAvant = adversaire.getPointsVie();
            String ligne = heros.getNom() + " attaque " + adversaire.getNom();

            vue.getBoutonAttaquer().doClick();
            vue.avancerAnimation(300);
            verifier(adversaire.getPointsVie() == pvAvant && !vue.getJournal().contains(ligne),
                    "aucune attaque métier avant 360 ms");
            verifier(!vue.isAnimationSpecialJoueur(),
                    "l'attaque normale ne bascule pas dans la phase compétence");

            vue.avancerAnimation(360);
            verifier(adversaire.getPointsVie() < pvAvant,
                    "dégâts normaux appliqués exactement à 360 ms");
            verifier(compterOccurrences(vue.getJournal(), ligne) == 1,
                    "attaque normale journalisée une seule fois");
            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation d'attaque normale terminée");
        } finally {
            if (fenetre[0] != null) {
                fenetre[0].dispose();
            }
        }
    }

    private static void testDefenseNormaleInchangee() {
        GameState etat = new GameState();
        Mage heros = new Mage("Hero-Reg-Defense");
        etat.setPersonnage(heros);
        Personnage adversaire = new Guerrier("Cible-Reg-Defense");
        JFrame[] fenetre = new JFrame[1];
        CombatPanel vue = preparerVue(etat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER), 501, fenetre);
        try {
            String ligne = heros.getNom() + " se defend";

            vue.getBoutonDefendre().doClick();
            vue.avancerAnimation(260);
            verifier(!vue.getJournal().contains(ligne),
                    "aucune garde métier avant 320 ms");
            verifier(!vue.isAnimationSpecialJoueur(),
                    "la défense normale ne bascule pas dans la phase compétence");

            vue.avancerAnimation(320);
            verifier(vue.getJournal().contains(ligne),
                    "garde journalisée exactement à 320 ms");
            verifier(compterOccurrences(vue.getJournal(), ligne) == 1,
                    "garde normale journalisée une seule fois");
            vue.avancerAnimation(900);
            verifier(!vue.isAnimationEnCours(), "animation de défense normale terminée");
        } finally {
            if (fenetre[0] != null) {
                fenetre[0].dispose();
            }
        }
    }

    private static CombatPanel preparerVue(GameState etat, Personnage adversaire,
                                           SelecteurAction ia, int graine,
                                           JFrame[] fenetre) {
        ControleurCombat controleur = new ControleurCombat(etat, adversaire, ia,
                new Hasard(graine), null);
        CombatPanel vue = new CombatPanel(controleur);
        JFrame frame = new JFrame("Animation compétence joueur");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.add(vue);
        frame.setSize(1160, 740);
        frame.setVisible(true);
        frame.doLayout();
        frame.validate();
        fenetre[0] = frame;
        verifier(vue.isShowing(), "vue de combat affichée");
        Timer timer = (Timer) lireChamp(vue, "timerAnimation");
        verifier(timer != null, "Timer Swing unique disponible");
        timer.stop();
        return vue;
    }

    private static void verifierBoutonsBloques(CombatPanel vue) {
        verifier(!vue.getBoutonAttaquer().isEnabled(), "Attaquer bloqué pendant l'animation");
        verifier(!vue.getBoutonDefendre().isEnabled(), "Défendre bloqué pendant l'animation");
        verifier(!vue.getBoutonCompetence().isEnabled(), "Compétence bloquée pendant l'animation");
        verifier(!vue.getBoutonSoigner().isEnabled(), "Soigner bloqué pendant l'animation");
        verifier(!vue.getBoutonRetour().isEnabled(), "Retour bloqué pendant l'animation");
    }

    private static void verifierBoutonsActifs(CombatPanel vue) {
        verifier(vue.getBoutonAttaquer().isEnabled(), "Attaquer réactivé après l'animation");
        verifier(vue.getBoutonDefendre().isEnabled(), "Défendre réactivé après l'animation");
        verifier(vue.getBoutonRetour().isEnabled(), "Retour réactivé après l'animation");
    }

    private static int ressource(Personnage personnage) {
        if (personnage instanceof Paladin) {
            return ((Paladin) personnage).getFoi();
        }
        if (personnage instanceof Magique) {
            return ((Magique) personnage).getMana();
        }
        return personnage.getEndurance();
    }

    private static int compterOccurrences(String texte, String morceau) {
        int total = 0;
        int index = 0;
        while ((index = texte.indexOf(morceau, index)) >= 0) {
            total++;
            index += morceau.length();
        }
        return total;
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

    private static void verifier(boolean condition, String message) {
        verifications++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Stratégie déterministe employée uniquement par ces vérifications. */
    private static final class SelecteurFixe implements SelecteurAction {

        private final ActionCombat action;
        private final Competence competence;

        private SelecteurFixe(ActionCombat action) {
            this(action, null);
        }

        private SelecteurFixe(ActionCombat action, Competence competence) {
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
}
