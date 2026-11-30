package test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import combat.Combat;
import combat.ResultatCombat;
import interfaces.SelecteurAction;
import interfaces.Soignable;
import main.JeuRpgConsole;
import main.SelecteurActionConsole;
import model.ActionCombat;
import model.Archer;
import model.Arme;
import model.Competence;
import model.DifficulteIA;
import model.Guerrier;
import model.Joueur;
import model.Mage;
import model.Paladin;
import model.Personnage;
import model.PersonnageMagique;
import model.TypeCompetence;
import model.TypePersonnage;
import service.FabriqueIA;
import service.FabriquePersonnage;
import service.HistoriqueCombat;
import service.SelecteurActionAleatoire;
import service.SelecteurActionStrategique;
import util.Clavier;
import util.ConstantesJeu;
import util.Hasard;
import util.Validateurs;

/**
 * Suite de tests Java simple, sans JUnit.
 *
 * <p>Chaque méthode vérifie une règle demandée dans le plan de test.
 * La méthode {@link #verifier(boolean, String)} lève une {@code AssertionError}
 * elle-même : il n'est donc pas nécessaire d'activer l'option {@code -ea}
 * de la machine virtuelle Java.</p>
 *
 * <p>Dans Eclipse : Run As > Java Application.</p>
 */
public final class TestsRpg {

    private static int nombreTests = 0;

    private TestsRpg() {
        throw new AssertionError("Classe de tests : instanciation interdite.");
    }

    /** Stratégie de test : retourne toujours la même action. */
    private static class SelecteurFixe implements SelecteurAction {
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

    /** Personnage de test qui compte les appels aux deux surcharges de attaquer. */
    private static class PersonnageEspion extends Personnage {
        private int appelsAvecHasard;
        private int appelsSansHasard;
        private Hasard dernierHasard;

        PersonnageEspion(String nom) {
            super(nom, ConstantesJeu.POINTS_VIE_DE_BASE, ConstantesJeu.FORCE_DE_BASE,
                    ConstantesJeu.DEFENSE_DE_BASE, ConstantesJeu.ENDURANCE_DE_BASE);
        }

        @Override
        public String getClasse() {
            return "Espion";
        }

        @Override
        protected int calculerBonusClasse() {
            return 0;
        }

        @Override
        public void utiliserCompetenceSpeciale(Personnage cible) {
            // Aucune compétence dans ce personnage de test.
        }

        @Override
        public Competence getCompetenceSpeciale() {
            return null;
        }

        @Override
        public int attaquer(Personnage cible) {
            appelsSansHasard++;
            return super.attaquer(cible);
        }

        @Override
        public int attaquer(Personnage cible, Hasard hasard) {
            appelsAvecHasard++;
            dernierHasard = hasard;
            return super.attaquer(cible, hasard);
        }
    }

    public static void main(String[] args) {
        System.out.println("=== TESTS DU JEU DE COMBAT RPG ===");

        testCreationPersonnage();
        testSurchargeConstructeurs();
        testAttaqueEtDegats();
        testDefense();
        testSoinSansDepassement();
        testCompetencesSpeciales();
        testCompetencesPhase6();
        testExperienceEtNiveau();
        testVictoireEtDefaite();
        testValidations();
        testPolymorphisme();
        testRedefinitionAttaquer();
        testDispatchAttaquer();
        testAttaquePolymorphiqueParClasseEnCombat();
        testListeCombattants();
        testStrategieIA();
        testStrategieIAPhase7();
        testSelecteurConsole();

        System.out.println("=== " + nombreTests + " VERIFICATIONS REUSSIES ===");
        System.out.println("TOUS LES TESTS PASSENT");
    }

    /** Vérifie la création des quatre types via la fabrique. */
    private static void testCreationPersonnage() {
        Personnage guerrier = FabriquePersonnage.creer(TypePersonnage.GUERRIER, "Gork");
        Personnage mage = FabriquePersonnage.creer(TypePersonnage.MAGE, "Merlin");
        Personnage archer = FabriquePersonnage.creer(TypePersonnage.ARCHER, "Robin");
        Personnage paladin = FabriquePersonnage.creer(TypePersonnage.PALADIN, "Lumina");

        verifier(guerrier instanceof Guerrier, "la fabrique doit creer un Guerrier");
        verifier(mage instanceof Mage, "la fabrique doit creer un Mage");
        verifier(archer instanceof Archer, "la fabrique doit creer un Archer");
        verifier(paladin instanceof Paladin, "la fabrique doit creer un Paladin");

        verifier("Gork".equals(guerrier.getNom()), "le nom doit etre conserve");
        verifier("Guerrier".equals(guerrier.getClasse()), "getClasse doit etre polymorphique");
        verifier(guerrier.estVivant(), "un personnage cree est vivant");
        verifier(guerrier.getPointsVie() == guerrier.getPointsVieMax(), "PV initiaux = PV maximum");
        verifier(guerrier.getNiveau() == ConstantesJeu.NIVEAU_INITIAL, "niveau initial");
        verifier(guerrier.getExperience() == ConstantesJeu.EXPERIENCE_INITIALE, "experience initiale");
        verifier(guerrier.getCompetences().size() >= 1, "chaque personnage a une competence");

        Personnage adversaire = FabriquePersonnage.creerAdversaireAleatoire(new Hasard(3));
        verifier(adversaire != null, "un adversaire aleatoire doit etre cree");
        verifier(adversaire.getNom().startsWith("Adversaire "), "nom de l'adversaire");

        System.out.println("OK - creation des personnages");
    }

    /** Vérifie les constructeurs surcharges dans plusieurs classes. */
    private static void testSurchargeConstructeurs() {
        Arme simple = new Arme("Epee");
        Arme complete = new Arme("Epee", 3, 1);
        verifier(simple.getBonusAttaque() == 0, "constructeur simple d'Arme");
        verifier(complete.getBonusAttaque() == 3, "constructeur complet d'Arme");
        verifier(complete.getBonusDefense() == 1, "bonus de defense de l'arme");

        Competence courte = new Competence("Frappe", 5);
        Competence longue = new Competence("Frappe", "Description", 5, 2,
                model.TypeRessource.ENDURANCE, 2);
        verifier(courte.getCout() == 2, "constructeur simple de Competence");
        verifier("Description".equals(longue.getDescription()), "constructeur complet de Competence");
        verifier(!courte.estSoin(), "une competence generique est une attaque");
        verifier(longue.getTypeCompetence() == TypeCompetence.ATTAQUE, "type de competence par defaut");

        Competence soin = new Competence("Soin", "Rend des PV", 10, 3,
                model.TypeRessource.MANA, 2, TypeCompetence.SOIN);
        verifier(soin.estSoin(), "surcharge avec type de competence explicite");

        Guerrier guerrier = new Guerrier("Gork", new Arme("Hache", 4, 0));
        verifier("Hache".equals(guerrier.getArme().getNom()), "surcharge du constructeur de Guerrier");

        Hasard hasard = new Hasard(12);
        verifier(hasard.entre(1, 1) == 1, "constructeur Hasard avec graine");
        verifier(hasard.probabilite(0.0) == false, "probabilite nulle");

        Joueur joueur = new Joueur("Alice", guerrier);
        verifier(joueur.getPersonnage() == guerrier, "surcharge du constructeur de Joueur");

        System.out.println("OK - surcharge des constructeurs");
    }

    /** Vérifie le calcul des degats de l'attaque normale. */
    private static void testAttaqueEtDegats() {
        Guerrier attaquant = new Guerrier("Attaquant");
        Archer cible = new Archer("Cible");

        int bonusHasard = new Hasard(5).entre(0, ConstantesJeu.BONUS_HASARD_MAX);
        int bonusArme = attaquant.getArme().getBonusAttaque();
        int attendu = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                attaquant.getForce() + 2 + bonusArme + bonusHasard - cible.getDefenseTotale());

        int pvAvant = cible.getPointsVie();
        int degats = attaquant.attaquer(cible, new Hasard(5));

        verifier(degats == attendu, "degats exacts : attendu " + attendu + ", obtenu " + degats);
        verifier(cible.getPointsVie() == pvAvant - degats, "les PV doivent baisser du montant des degats");
        verifier(cible.getPointsVie() >= 0, "les PV ne peuvent pas etre negatifs");

        System.out.println("OK - attaque et calcul des degats (" + degats + ")");
    }

    /** Vérifie que la defense reduit les degats et est consommee. */
    private static void testDefense() {
        Guerrier attaquant = new Guerrier("Attaquant");
        Archer cible = new Archer("Cible");

        int degatsNormaux = attaquant.attaquer(cible, new Hasard(9));
        cible.seDefendre();
        verifier(cible.isEnDefense(), "la posture de defense doit etre active");
        int degatsDefendus = attaquant.attaquer(cible, new Hasard(9));

        verifier(degatsDefendus < degatsNormaux, "la defense doit reduire les degats");
        verifier(!cible.isEnDefense(), "la defense doit etre consommee apres une attaque");

        System.out.println("OK - defense (" + degatsNormaux + " -> " + degatsDefendus + ")");
    }

    /** Vérifie le soin, son plafond et son refus sur cible pleine. */
    private static void testSoinSansDepassement() {
        Mage mage = new Mage("Soigneur");
        Guerrier blesse = new Guerrier("Blesse");
        Soignable soignable = (Soignable) mage;

        blesse.subirDegats(30, true);
        int pvAvant = blesse.getPointsVie();
        int manaAvant = mage.getMana();

        int soin = soignable.soigner(blesse);
        verifier(soin > 0, "le soin doit rendre des PV");
        verifier(blesse.getPointsVie() == pvAvant + soin, "montant du soin exact");
        verifier(mage.getMana() == manaAvant - 5, "le soin magique consomme 5 mana");

        blesse.subirDegats(2, true);
        int avantPlafond = blesse.getPointsVie();
        int soinVersMax = soignable.soigner(blesse);
        verifier(blesse.getPointsVie() <= blesse.getPointsVieMax(), "aucun depassement des PV maximum");
        verifier(blesse.getPointsVie() == Math.min(blesse.getPointsVieMax(), avantPlafond + soinVersMax),
                "soin plafonne correctement");

        Guerrier plein = new Guerrier("Plein");
        verifier(!soignable.peutSoigner(plein), "un soin sur cible pleine doit etre refuse");
        doitEchouer(new Runnable() {
            @Override
            public void run() {
                soignable.soigner(plein);
            }
        }, "soigner une cible pleine doit lever une exception");

        System.out.println("OK - soin, plafond PV et ressources");
    }

    /** Vérifie les competences speciales et leurs ressources. */
    private static void testCompetencesSpeciales() {
        Mage mage = new Mage("Merlin");
        Paladin paladin = new Paladin("Lumina");
        Archer archer = new Archer("Robin");
        Guerrier guerrier = new Guerrier("Gork");
        Personnage cible = new Guerrier("Cible");

        int manaAvant = mage.getMana();
        mage.utiliserCompetenceSpeciale(cible);
        verifier(mage.getMana() == manaAvant - 6, "Boule de feu consomme 6 mana");

        int foiAvant = paladin.getFoi();
        paladin.utiliserCompetenceSpeciale(cible);
        verifier(paladin.getFoi() == foiAvant - 1, "Lumiere sacree consomme 1 foi");

        int enduranceArcher = archer.getEndurance();
        archer.utiliserCompetenceSpeciale(cible);
        verifier(archer.getEndurance() == enduranceArcher - 2, "Tir precis consomme 2 endurance");

        int enduranceGuerrier = guerrier.getEndurance();
        guerrier.utiliserCompetenceSpeciale(cible);
        verifier(guerrier.getEndurance() == enduranceGuerrier - 2, "Coup puissant consomme 2 endurance");

        verifier(cible.getPointsVie() < cible.getPointsVieMax(), "les competences doivent infliger des degats");
        verifier(!cible.estVivant() || cible.getPointsVie() >= 0, "PV jamais negatifs apres competences");

        System.out.println("OK - competences speciales et ressources");
    }

    /** Vérifie l'experience, les seuils et la montee de niveau. */
    private static void testExperienceEtNiveau() {
        Guerrier guerrier = new Guerrier("Hero");
        int forceInitiale = guerrier.getForce();
        int defenseInitiale = guerrier.getDefense();

        boolean montee = guerrier.ajouterExperience(250);
        verifier(montee, "250 XP doivent declencher une montee de niveau");
        verifier(guerrier.getNiveau() == 3, "deux niveaux doivent etre gagnes");
        verifier(guerrier.getForce() == forceInitiale + 2 * ConstantesJeu.GAIN_FORCE, "force apres niveau");
        verifier(guerrier.getDefense() == defenseInitiale + 2 * ConstantesJeu.GAIN_DEFENSE, "defense apres niveau");
        verifier(guerrier.getPointsVie() == guerrier.getPointsVieMax(), "PV restaures a la montee de niveau");

        Guerrier petit = new Guerrier("Petit");
        verifier(!petit.ajouterExperience(50), "50 XP ne doivent pas encore monter de niveau");

        System.out.println("OK - experience et level up");
    }

    /** Vérifie victoire, defaite, resultat, palmares et historique. */
    private static void testVictoireEtDefaite() {
        Personnage heros = new Guerrier("Heros");
        Personnage ennemi = new Archer("Cible");
        ennemi.subirDegats(ennemi.getPointsVie() - 1, true);

        Combat combatVictoire = new Combat(heros, ennemi,
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new Hasard(1));
        ResultatCombat victoire = combatVictoire.demarrer();

        verifier(victoire.getVainqueur() == heros, "le heros doit gagner");
        verifier(!ennemi.estVivant(), "l'ennemi doit etre vaincu");
        verifier(ennemi.getPointsVie() == 0, "PV du vaincu = 0");
        verifier(victoire.getExperienceGagnee() == 60, "XP = 50 + 10 * niveau ennemi");
        verifier(victoire.getNombreTours() == 1, "victoire au premier tour");
        verifier(victoire.getJournal().size() >= 1, "le journal doit contenir des actions");
        verifier(victoire.getResume().contains("RESULTAT DU COMBAT"), "resume du resultat");

        Joueur joueur = new Joueur("Alice", new Mage("AliceMage"));
        Personnage boss = new Guerrier("Boss");
        Combat combatDefaite = new Combat(joueur, boss,
                new SelecteurFixe(ActionCombat.DEFENDRE), new Hasard(2));
        ResultatCombat defaite = combatDefaite.demarrer();

        verifier(defaite.getVainqueur() == boss, "le boss doit gagner");
        verifier(!joueur.getPersonnage().estVivant(), "le joueur doit etre vaincu");

        HistoriqueCombat historique = new HistoriqueCombat();
        historique.ajouter(joueur, defaite);
        verifier(joueur.getDefaites() == 1, "une defaite doit etre enregistree");
        verifier(joueur.getVictoires() == 0, "aucune victoire pour ce joueur");
        verifier(historique.getCombats().size() == 1, "un combat dans l'historique");
        verifier(historique.getResume().contains("Combat n"), "resume de l'historique");

        System.out.println("OK - victoire, defaite, resultat et historique");
    }

    /** Vérifie les validations et la gestion des saisies invalides. */
    private static void testValidations() {
        doitEchouer(new Runnable() {
            @Override
            public void run() {
                Validateurs.texteObligatoire("   ");
            }
        }, "un texte vide doit etre refuse");

        doitEchouer(new Runnable() {
            @Override
            public void run() {
                Validateurs.entierEntre(11, 1, 10);
            }
        }, "un entier hors intervalle doit etre refuse");

        Personnage attaquant = new Guerrier("A");
        Personnage cible = new Archer("B");
        doitEchouer(new Runnable() {
            @Override
            public void run() {
                attaquant.subirDegats(-1);
            }
        }, "des degats negatifs doivent etre refuses");

        cible.subirDegats(cible.getPointsVie(), true);
        doitEchouer(new Runnable() {
            @Override
            public void run() {
                attaquant.attaquer(cible, new Hasard(1));
            }
        }, "un personnage vaincu ne peut pas etre attaque");

        InputStream entreeOriginale = System.in;
        try {
            System.setIn(new ByteArrayInputStream("abc\n3\n".getBytes(StandardCharsets.UTF_8)));
            Clavier clavier = new Clavier();
            int valeur = clavier.lireEntier("Test saisie : ", 1, 10);
            verifier(valeur == 3, "la saisie invalide doit etre reposee puis acceptee");
        } finally {
            System.setIn(entreeOriginale);
        }

        System.out.println("OK - validations et saisies invalides");
    }

    /** Vérifie le polymorphisme reel via references abstraites et interfaces. */
    private static void testPolymorphisme() {
        Personnage[] groupe = {
                new Guerrier("Gork"),
                new Archer("Robin"),
                new Mage("Merlin"),
                new Paladin("Lumina")
        };
        String[] classesAttendues = {"Guerrier", "Archer", "Mage", "Paladin"};

        for (int i = 0; i < groupe.length; i++) {
            verifier(classesAttendues[i].equals(groupe[i].getClasse()),
                    "dispatch dynamique de getClasse pour " + classesAttendues[i]);
            verifier(groupe[i].toString().startsWith(classesAttendues[i]),
                    "dispatch dynamique de toString pour " + classesAttendues[i]);
        }

        SelecteurAction ia = new SelecteurActionAleatoire(new Hasard(4));
        verifier(ia.choisirAction(groupe[0]) != null, "le contrat SelecteurAction est respecte");

        Mage mage = (Mage) groupe[2];
        Paladin paladin = (Paladin) groupe[3];
        Personnage cible = new Guerrier("CibleBlessee");
        cible.subirDegats(40, true);

        Soignable soigneurMage = mage;
        Soignable soigneurPaladin = paladin;
        int pvAvant = cible.getPointsVie();
        int soinMage = soigneurMage.soigner(cible);
        int soinPaladin = soigneurPaladin.soigner(cible);

        verifier(soinMage > 0 && soinPaladin > 0, "les deux soigneurs doivent fonctionner");
        verifier(cible.getPointsVie() == pvAvant + soinMage + soinPaladin,
                "les deux implementations de Soignable sont interpellables");
        verifier(mage.getMana() < mage.getManaMax(), "le mage consomme du mana");
        verifier(paladin.getFoi() < paladin.getFoiMax(), "le paladin consomme de la foi");

        System.out.println("OK - polymorphisme et interfaces");
    }

    /** Verifie la redefinition de attaquer(Personnage) via une List<Personnage>. */
    private static void testRedefinitionAttaquer() {
        List<Personnage> attaquants = new ArrayList<Personnage>();
        attaquants.add(new Guerrier("Poly-Guerrier"));
        attaquants.add(new Mage("Poly-Mage"));
        attaquants.add(new Archer("Poly-Archer"));
        attaquants.add(new Paladin("Poly-Paladin"));

        Class<?>[] classesConcretes = {
                Guerrier.class, Mage.class, Archer.class, Paladin.class
        };

        try {
            Method contrat = Personnage.class.getMethod("attaquer", Personnage.class);
            verifier(contrat.getReturnType() == int.class,
                    "attaquer(Personnage) doit retourner les degats infliges");

            for (int i = 0; i < attaquants.size(); i++) {
                Personnage attaquant = attaquants.get(i);
                Class<?> classeAttendue = classesConcretes[i];
                Method redefinition = attaquant.getClass().getMethod("attaquer", Personnage.class);

                verifier(redefinition.getDeclaringClass() == classeAttendue,
                        "attaquer(Personnage) redefinie dans " + classeAttendue.getSimpleName());
                verifier(redefinition.getReturnType() == int.class,
                        "signature de attaquer(Personnage) dans " + classeAttendue.getSimpleName());

                Personnage cible = new Guerrier("Cible-Poly-" + i);
                int pvAvant = cible.getPointsVie();
                int attaqueBase = attaquant.getAttaqueTotale();
                int defenseCible = cible.getDefenseTotale();
                int degatsMin = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                        attaqueBase - defenseCible);
                int degatsMax = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                        attaqueBase + ConstantesJeu.BONUS_HASARD_MAX - defenseCible);

                int degats = attaquant.attaquer(cible);

                verifier(degats >= degatsMin && degats <= degatsMax,
                        "degats via List<Personnage> coherents pour " + classeAttendue.getSimpleName());
                verifier(cible.getPointsVie() == pvAvant - degats,
                        "PV de la cible mis a jour pour " + classeAttendue.getSimpleName());
            }
        } catch (NoSuchMethodException e) {
            throw new AssertionError("attaquer(Personnage) introuvable : " + e.getMessage());
        }

        verifier(attaquants.size() == 4, "la liste contient les quatre classes concretes");
        System.out.println("OK - redefinition de attaquer et polymorphisme List<Personnage>");
    }

    /** Prouve que le combat invoque attaquer(Personnage) avec le Hasard injecté. */
    private static void testDispatchAttaquer() {
        Class<?>[] classesConcretes = {
                Guerrier.class, Mage.class, Archer.class, Paladin.class
        };
        for (Class<?> classe : classesConcretes) {
            try {
                Method surcharge = classe.getDeclaredMethod(
                        "attaquer", Personnage.class, Hasard.class);
                verifier(surcharge.getDeclaringClass() == classe,
                        "attaquer(Personnage, Hasard) redéfini dans " + classe.getSimpleName());
                verifier(surcharge.getReturnType() == int.class,
                        "signature de attaquer(Personnage, Hasard) dans " + classe.getSimpleName());
            } catch (NoSuchMethodException e) {
                throw new AssertionError("surcharge attaquer(Personnage, Hasard) absente de "
                        + classe.getSimpleName() + " : " + e.getMessage());
            }
        }

        // Appel via une référence abstraite : la redéfinition de la classe réelle est exécutée.
        PersonnageEspion espionDirect = new PersonnageEspion("Espion-Direct");
        Personnage reference = espionDirect;
        reference.attaquer(new Guerrier("Cible-Directe"), new Hasard(11));
        verifier(espionDirect.appelsAvecHasard == 1,
                "un appel via Personnage déclenche la redéfinition à 2 arguments");

        // La surcharge sans Hasard délègue au même chemin polymorphique.
        PersonnageEspion espionSimple = new PersonnageEspion("Espion-Simple");
        espionSimple.attaquer(new Guerrier("Cible-Simple"));
        verifier(espionSimple.appelsAvecHasard == 1,
                "attaquer(Personnage) délègue à la surcharge redéfinie");
        verifier(espionSimple.dernierHasard != null,
                "un appel direct crée un générateur local quand aucun n'est lié");

        // Combat réel : le moteur appelle bien attaquer(Personnage) sur la
        // référence abstraite, et le générateur injecté traverse ce dispatch.
        Hasard hasardCombat = new Hasard(12);
        PersonnageEspion espionCombat = new PersonnageEspion("Espion-Combat");
        Personnage adversaire = new Guerrier("Adversaire-Espion");
        adversaire.subirDegats(adversaire.getPointsVie() - 1, true);
        ResultatCombat resultat = new Combat(espionCombat, adversaire,
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new SelecteurFixe(ActionCombat.DEFENDRE),
                hasardCombat).demarrer();
        verifier(espionCombat.appelsSansHasard >= 1,
                "le combat appelle la surcharge polymorphique attaquer(Personnage)");
        verifier(espionCombat.appelsAvecHasard >= 1,
                "attaquer(Personnage) délègue à la surcharge redéfinie");
        verifier(espionCombat.dernierHasard == hasardCombat,
                "le combat transmet exactement le Hasard injecté");
        verifier(espionCombat.getHasardAttaque() == null,
                "le générateur injecté est libéré après l'attaque");
        verifier(resultat.getVainqueur() == espionCombat,
                "le combat reste fonctionnel avec le dispatch polymorphique");

        // Le générateur injecté et la règle de dégâts sont inchangés.
        Personnage attaquantA = new Guerrier("Deterministe-A");
        Personnage attaquantB = new Guerrier("Deterministe-A");
        Personnage cibleA = new Archer("Deterministe-C");
        Personnage cibleB = new Archer("Deterministe-C");
        int valeurAlea = new Hasard(1234).entre(0, ConstantesJeu.BONUS_HASARD_MAX);
        int degatsA = attaquantA.attaquer(cibleA, new Hasard(1234));
        int degatsB = attaquantB.attaquer(cibleB, new Hasard(1234));
        int attendu = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                attaquantA.getAttaqueTotale() + valeurAlea - cibleA.getDefenseTotale());
        verifier(degatsA == degatsB, "le Hasard injecté reste déterministe");
        verifier(degatsA == attendu, "la règle de dégâts est inchangée");

        ResultatCombat premier = new Combat(
                new Mage("Det-Mage"), new Archer("Det-Archer"),
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new SelecteurFixe(ActionCombat.ATTAQUER), new Hasard(77)).demarrer();
        ResultatCombat second = new Combat(
                new Mage("Det-Mage"), new Archer("Det-Archer"),
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new SelecteurFixe(ActionCombat.ATTAQUER), new Hasard(77)).demarrer();
        verifier(premier.getJournal().equals(second.getJournal()),
                "le journal d'un combat avec la même graine reste identique");
        verifier(premier.getVainqueur().getClasse().equals(second.getVainqueur().getClasse()),
                "le vainqueur reste déterministe avec la même graine");

        System.out.println("OK - dispatch polymorphique de attaquer pendant le combat");
    }

    /**
     * Vérifie que chaque classe concrete attaque avec ses propres valeurs quand
     * le combat passe par attaquer(Personnage), et que Paladin reste distinct
     * de Guerrier malgré son heritage.
     */
    private static void testAttaquePolymorphiqueParClasseEnCombat() {
        Personnage[] attaquants = {
                new Guerrier("Combat-Guerrier"),
                new Mage("Combat-Mage"),
                new Archer("Combat-Archer"),
                new Paladin("Combat-Paladin")
        };
        int[] degatsParClasse = new int[attaquants.length];

        for (int i = 0; i < attaquants.length; i++) {
            Personnage attaquant = attaquants[i];
            Personnage cible = new Guerrier("Cible-Combat-" + i);
            int pvAvant = cible.getPointsVie();
            Hasard hasard = new Hasard(101);
            Combat combat = new Combat(attaquant, cible,
                    new SelecteurFixe(ActionCombat.ATTAQUER),
                    new SelecteurFixe(ActionCombat.DEFENDRE), hasard);
            combat.initialiser();
            List<String> lignes = combat.jouerTour(ActionCombat.ATTAQUER, null);

            int bonusHasard = new Hasard(101).entre(0, ConstantesJeu.BONUS_HASARD_MAX);
            int attendu = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                    attaquant.getAttaqueTotale() + bonusHasard - cible.getDefenseTotale());
            verifier(lignes.size() == 1,
                    attaquant.getClasse() + " : une seule ligne de journal pour le tour");
            verifier(lignes.get(0).contains(" inflige " + attendu + " degats."),
                    attaquant.getClasse()
                            + " : dégats calculés depuis sa propre attaque polymorphe");
            verifier(cible.getPointsVie() == pvAvant - attendu,
                    attaquant.getClasse() + " : PV cohérents avec le dégât intervenu");
            verifier(attaquant.getHasardAttaque() == null,
                    attaquant.getClasse() + " : générateur libéré après l'attaque");
            degatsParClasse[i] = attendu;
        }

        verifier(degatsParClasse[3] == degatsParClasse[0] + 1,
                "Paladin reste distingué du Guerrier malgré l'héritage ("
                        + degatsParClasse[0] + " -> " + degatsParClasse[3] + ")");
        System.out.println("OK - attaque polymorphique par classe pendant le combat");
    }

    /** Vérifie que le moteur stocke les deux combattants dans une List<Personnage>. */
    private static void testListeCombattants() {
        Personnage heros = new Guerrier("Heros-Liste");
        Personnage adversaire = new Archer("Adversaire-Liste");
        Combat combat = new Combat(heros, adversaire,
                new SelecteurFixe(ActionCombat.DEFENDRE),
                new SelecteurFixe(ActionCombat.DEFENDRE), new Hasard(31));

        try {
            Field champ = Combat.class.getDeclaredField("combattants");
            champ.setAccessible(true);
            Object valeur = champ.get(combat);
            verifier(valeur instanceof List, "Combat stocke une List de combattants");
            @SuppressWarnings("unchecked")
            List<Personnage> combattants = (List<Personnage>) valeur;
            verifier(combattants.size() == 2, "la liste contient exactement deux combattants");
            verifier(combattants.get(0) == heros, "le premier combattant est le heros");
            verifier(combattants.get(1) == adversaire, "le second combattant est l'adversaire");
        } catch (NoSuchFieldException e) {
            throw new AssertionError("champ combattants absent de Combat : " + e.getMessage());
        } catch (IllegalAccessException e) {
            throw new AssertionError("champ combattants inaccessible : " + e.getMessage());
        }

        combat.initialiser();
        verifier(combat.estTourPremier(), "le tour commence par le premier element de la liste");
        verifier(combat.getAttaquantCourant() == heros, "attaquant initial = element 0");
        verifier(combat.getCibleCourante() == adversaire, "cible initiale = element 1");
        combat.jouerTour(ActionCombat.DEFENDRE, null);
        verifier(!combat.estTourPremier(), "alternance apres un tour");
        verifier(combat.getAttaquantCourant() == adversaire, "attaquant suivant = element 1");
        verifier(combat.getCibleCourante() == heros, "cible suivante = element 0");

        Personnage vainqueurAttendu = new Mage("Vainqueur-Liste");
        Personnage perdantAttendu = new Guerrier("Perdant-Liste");
        perdantAttendu.subirDegats(perdantAttendu.getPointsVieMax() - 1, true);
        Combat combatTermine = new Combat(vainqueurAttendu, perdantAttendu,
                new SelecteurFixe(ActionCombat.ATTAQUER),
                new SelecteurFixe(ActionCombat.DEFENDRE), new Hasard(37));
        ResultatCombat resultat = combatTermine.demarrer();
        verifier(resultat.getVainqueur() == vainqueurAttendu,
                "le vainqueur provient de la liste des combattants");
        verifier(resultat.getPerdant() == perdantAttendu,
                "le perdant provient de la liste des combattants");
    }

    /**
     * Verifie que l'IA ne propose jamais un soin impossible et que des combats
     * contre un mage controlé par l'IA se terminent sans exception.
     * (Regression : l'ancienne IA proposait SOIGNER même à pleine vie.)
     */
    private static void testStrategieIA() {
        Mage magePlein = new Mage("IA-Plein");
        int competencesAttaqueMage = 0;
        for (Competence competence : magePlein.getCompetences()) {
            if (competence.getTypeCompetence() == TypeCompetence.ATTAQUE) {
                competencesAttaqueMage++;
            }
        }
        verifier(competencesAttaqueMage == 1, "le mage a une seule competence d'attaque");

        for (int graine = 0; graine < 25; graine++) {
            SelecteurActionAleatoire ia = new SelecteurActionAleatoire(new Hasard(graine));
            for (int tour = 0; tour < 20; tour++) {
                verifier(ia.choisirAction(magePlein) != ActionCombat.SOIGNER,
                        "l'IA ne doit pas proposer un soin impossible");
                Competence choisie = ia.choisirCompetence(magePlein);
                verifier(choisie == null || !choisie.estSoin(),
                        "l'IA ne doit pas choisir un soin comme attaque speciale");
            }
        }

        for (int graine = 0; graine < 25; graine++) {
            Mage mage = new Mage("IA-Mage");
            Guerrier cible = new Guerrier("Adversaire");
            ResultatCombat resultat = new Combat(mage, cible,
                    new SelecteurActionAleatoire(new Hasard(graine)),
                    new SelecteurActionAleatoire(new Hasard(graine + 1000)),
                    new Hasard(graine + 2000)).demarrer();
            verifier(resultat != null, "le combat IA doit produire un resultat");
            verifier(resultat.getJournal().size() >= 1, "le combat IA doit avoir un journal");
        }

        System.out.println("OK - strategie IA et soins impossibles evites");
    }

    /**
     * Phase 7 : vérifie les trois difficultés stratégiques, l'analyse des PV,
     * du mana, des cooldowns, des quatre compétences signature et l'absence
     * d'action impossible dans le moteur de combat inchangé.
     */
    private static void testStrategieIAPhase7() {
        Personnage cibleRobuste = new Guerrier("P7-Cible-Robuste");
        forcerPointsVie(cibleRobuste, 1000);

        for (DifficulteIA difficulte : DifficulteIA.values()) {
            SelecteurActionStrategique ia = FabriqueIA.creerSelecteur(
                    new Hasard(100), difficulte, cibleRobuste);
            verifier(ia.getDifficulte() == difficulte,
                    "la fabrique IA fournit la difficulte " + difficulte);
            verifier(ia.getStrategie() != null,
                    "la difficulte " + difficulte + " possede une strategie");
            verifier(ia.getAdversaire() == cibleRobuste,
                    "la difficulte " + difficulte + " recoit son adversaire");
        }

        JeuRpgConsole console = new JeuRpgConsole(new Hasard(101));
        verifier(console.getDifficulteIA() == DifficulteIA.NORMAL,
                "la console demarre avec la difficulte Normale");
        console.definirDifficulteIA(DifficulteIA.DIFFICILE);
        verifier(console.getDifficulteIA() == DifficulteIA.DIFFICILE,
                "la console conserve la difficulte choisie");

        String[] nomsClasses = {"Guerrier", "Mage", "Archer", "Paladin"};
        for (DifficulteIA difficulte : DifficulteIA.values()) {
            for (int classe = 0; classe < nomsClasses.length; classe++) {
                Personnage acteur = creerActeurPhase7("P7-Pauvre-" + classe, classe);
                forcerMana(acteur, 0);
                SelecteurActionStrategique ia = FabriqueIA.creerSelecteur(
                        new Hasard(200 + classe), difficulte, cibleRobuste);
                for (int tour = 0; tour < 20; tour++) {
                    ActionCombat action = ia.choisirAction(acteur);
                    verifier(actionEstPossiblePhase7(acteur, action),
                            difficulte + " ne propose que des actions possibles pour "
                                    + nomsClasses[classe] + " sans mana");
                    verifier(action != ActionCombat.COMPETENCE_SPECIALE,
                            difficulte + " refuse la competence sans mana pour "
                                    + nomsClasses[classe]);
                }
            }
        }

        for (DifficulteIA difficulte : DifficulteIA.values()) {
            for (int classe = 0; classe < nomsClasses.length; classe++) {
                Personnage acteur = creerActeurPhase7("P7-Cooldown-" + classe, classe);
                Competence signature = acteur.getCompetenceSpeciale();
                signature.declencherCooldown();
                SelecteurActionStrategique ia = FabriqueIA.creerSelecteur(
                        new Hasard(300 + classe), difficulte, cibleRobuste);
                for (int tour = 0; tour < 20; tour++) {
                    verifier(ia.choisirAction(acteur) != ActionCombat.COMPETENCE_SPECIALE,
                            difficulte + " refuse la competence en cooldown pour "
                                    + nomsClasses[classe]);
                }
            }
        }

        Mage magePlein = new Mage("P7-Mage-Plein");
        SelecteurActionStrategique normalMage = FabriqueIA.creerSelecteur(
                new Hasard(7), DifficulteIA.NORMAL, cibleRobuste);
        verifier(normalMage.choisirAction(magePlein) == ActionCombat.COMPETENCE_SPECIALE,
                "Normal utilise la competence avec le mana plein");
        Competence bouleDeFeu = normalMage.choisirCompetence(magePlein);
        verifier(bouleDeFeu != null && "Boule de feu".equals(bouleDeFeu.getNom()),
                "la competence choisie est Boule de feu");
        forcerMana(magePlein, 3);
        verifier(normalMage.choisirAction(magePlein) != ActionCombat.COMPETENCE_SPECIALE,
                "Normal renonce a la competence quand le mana est insuffisant");

        Paladin paladinBlesse = new Paladin("P7-Paladin-Blesse");
        paladinBlesse.subirDegats(30, true);
        SelecteurActionStrategique difficilePaladin = FabriqueIA.creerSelecteur(
                new Hasard(8), DifficulteIA.DIFFICILE, cibleRobuste);
        verifier(difficilePaladin.choisirAction(paladinBlesse) == ActionCombat.COMPETENCE_SPECIALE,
                "Difficile utilise Soin sacre quand le Paladin est blessé");
        Competence soinSacre = difficilePaladin.choisirCompetence(paladinBlesse);
        verifier(soinSacre != null && "Soin sacré".equals(soinSacre.getNom()),
                "la competence du Paladin est bien Soin sacre");

        Paladin paladinPlein = new Paladin("P7-Paladin-Plein");
        SelecteurActionStrategique diffPaladinPlein = FabriqueIA.creerSelecteur(
                new Hasard(9), DifficulteIA.DIFFICILE, cibleRobuste);
        verifier(diffPaladinPlein.choisirAction(paladinPlein) == ActionCombat.ATTAQUER,
                "Difficile ne gaspille pas Soin sacre a pleine vie");

        Guerrier guerrierBlesse = new Guerrier("P7-Guerrier-Blesse");
        guerrierBlesse.subirDegats(guerrierBlesse.getPointsVieMax()
                - guerrierBlesse.getPointsVieMax() / 4, true);
        SelecteurActionStrategique normalGuerrier = FabriqueIA.creerSelecteur(
                new Hasard(10), DifficulteIA.NORMAL, cibleRobuste);
        verifier(normalGuerrier.choisirAction(guerrierBlesse) == ActionCombat.DEFENDRE,
                "Normal se defend quand ses PV sont faibles et qu'il ne peut pas se soigner");

        Personnage adversaireFaible = new Guerrier("P7-Adversaire-Faible");
        forcerPointsVie(adversaireFaible, 4);
        Mage mageFinition = new Mage("P7-Mage-Finition");
        SelecteurActionStrategique diffFinition = FabriqueIA.creerSelecteur(
                new Hasard(11), DifficulteIA.DIFFICILE, adversaireFaible);
        verifier(diffFinition.choisirAction(mageFinition) == ActionCombat.ATTAQUER,
                "Difficile termine avec une attaque normale quand elle suffit");

        Guerrier guerrierAdapte = new Guerrier("P7-Guerrier-Adapte");
        SelecteurActionStrategique iaAdaptable = FabriqueIA.creerSelecteur(
                new Hasard(12), DifficulteIA.DIFFICILE, cibleRobuste);
        iaAdaptable.choisirAction(guerrierAdapte);
        guerrierAdapte.subirDegats(90, true);
        verifier(iaAdaptable.choisirAction(guerrierAdapte) == ActionCombat.DEFENDRE,
                "Difficile se defend apres avoir observe une attaque adverse");

        Guerrier facileAvecSpecial = new Guerrier("P7-Facile-Special");
        verifier(FabriqueIA.creerSelecteur(hasardConstant(true), DifficulteIA.FACILE, cibleRobuste)
                .choisirAction(facileAvecSpecial) == ActionCombat.COMPETENCE_SPECIALE,
                "Facile peut parfois utiliser sa competence signature");
        Guerrier facileSansSpecial = new Guerrier("P7-Facile-Attaque");
        verifier(FabriqueIA.creerSelecteur(hasardConstant(false), DifficulteIA.FACILE, cibleRobuste)
                .choisirAction(facileSansSpecial) == ActionCombat.ATTAQUER,
                "Facile reste souvent sur une simple attaque");
        Guerrier difficileSpecial = new Guerrier("P7-Difficile-Special");
        verifier(FabriqueIA.creerSelecteur(new Hasard(15), DifficulteIA.DIFFICILE, cibleRobuste)
                .choisirAction(difficileSpecial) == ActionCombat.COMPETENCE_SPECIALE,
                "Difficile analyse et utilise sa competence sans tirage aleatoire");

        String[] signatures = {"Coup puissant", "Boule de feu", "Tir multiple", "Soin sacré"};
        for (int classe = 0; classe < signatures.length; classe++) {
            for (DifficulteIA difficulte : DifficulteIA.values()) {
                Personnage acteur = creerActeurPhase7("P7-Signature-" + classe, classe);
                if (acteur instanceof Paladin) {
                    acteur.subirDegats(30, true);
                }
                SelecteurActionStrategique ia = FabriqueIA.creerSelecteur(
                        hasardConstant(true), difficulte, cibleRobuste);
                verifier(ia.choisirAction(acteur) == ActionCombat.COMPETENCE_SPECIALE,
                        difficulte + " choisit la competence speciale pour " + signatures[classe]);
                Competence competence = ia.choisirCompetence(acteur);
                verifier(competence != null && signatures[classe].equals(competence.getNom()),
                        difficulte + " retourne la signature " + signatures[classe]);
            }
        }

        Personnage herosCombat = new Mage("P7-Heros");
        forcerPointsVie(herosCombat, 1000);
        Personnage adversaireCombat = new Guerrier("P7-Adversaire-Combat");
        forcerPointsVie(adversaireCombat, 1000);
        SelecteurActionStrategique iaCombat = FabriqueIA.creerSelecteur(
                new Hasard(13), DifficulteIA.DIFFICILE, herosCombat);
        Combat combat = new Combat(herosCombat, adversaireCombat,
                new SelecteurFixe(ActionCombat.ATTAQUER), iaCombat, new Hasard(14));
        combat.initialiser();
        combat.jouerTour(ActionCombat.ATTAQUER, null);
        verifier(!combat.estTourPremier(), "le tour passe a l'IA stratégique");
        ActionCombat actionIA = iaCombat.choisirAction(adversaireCombat);
        verifier(actionEstPossiblePhase7(adversaireCombat, actionIA),
                "l'IA strategique propose une action jouable pendant le combat");
        Competence competenceIA = actionIA == ActionCombat.COMPETENCE_SPECIALE
                ? iaCombat.choisirCompetence(adversaireCombat) : null;
        combat.jouerTour(actionIA, competenceIA);
        verifier(combat.estTourPremier(), "le tour revient au joueur apres l'IA");
        verifier(combat.getNombreTours() == 2, "un tour joueur et un tour IA ont ete joues");
        for (String ligne : combat.getJournal()) {
            verifier(!ligne.contains("estimation") && !ligne.contains("contexte")
                            && !ligne.contains("score"),
                    "le journal ne revele pas les calculs internes de l'IA");
        }

        System.out.println("OK - IA strategique, trois difficultes et quatre competences");
    }

    /** Crée l'une des quatre classes concretes pour les tests de stratégie IA. */
    private static Personnage creerActeurPhase7(String nom, int index) {
        switch (index) {
            case 0:
                return new Guerrier(nom);
            case 1:
                return new Mage(nom);
            case 2:
                return new Archer(nom);
            case 3:
                return new Paladin(nom);
            default:
                throw new IllegalArgumentException("Index de classe inattendu : " + index);
        }
    }

    /** Fournit un Hasard deterministe pour forcer les branches de l'IA facile. */
    private static Hasard hasardConstant(final boolean valeur) {
        return new Hasard(0) {
            @Override
            public boolean probabilite(double seuil) {
                return valeur;
            }
        };
    }

    /** Vérifie qu'une action proposée par l'IA peut réellement être appliquée. */
    private static boolean actionEstPossiblePhase7(Personnage acteur, ActionCombat action) {
        if (action == null) {
            return false;
        }
        switch (action) {
            case ATTAQUER:
            case DEFENDRE:
                return true;
            case COMPETENCE_SPECIALE:
                Competence speciale = acteur.getCompetenceSpeciale();
                return speciale != null && acteur.peutUtiliserCompetence(speciale);
            case SOIGNER:
                return acteur instanceof Soignable && ((Soignable) acteur).peutSoigner(acteur);
            default:
                return false;
        }
    }

    /** Vérifie que la console ne propose que des actions réellement possibles. */
    private static void testSelecteurConsole() {
        InputStream entreeOriginale = System.in;
        try {
            Mage magePlein = new Mage("ConsoleMage");
            System.setIn(new ByteArrayInputStream("3\n1\n".getBytes(StandardCharsets.UTF_8)));
            SelecteurActionConsole selecteur = new SelecteurActionConsole(new Clavier());
            verifier(selecteur.choisirAction(magePlein) == ActionCombat.COMPETENCE_SPECIALE,
                    "la console doit proposer la competence speciale");
            Competence choisie = selecteur.choisirCompetence(magePlein);
            verifier(choisie != null && !choisie.estSoin(),
                    "la console ne doit proposer qu'une competence d'attaque");

            Mage mageBlesse = new Mage("ConsoleBlesse");
            mageBlesse.subirDegats(30, true);
            System.setIn(new ByteArrayInputStream("4\n".getBytes(StandardCharsets.UTF_8)));
            SelecteurActionConsole selecteurBlesse = new SelecteurActionConsole(new Clavier());
            verifier(selecteurBlesse.choisirAction(mageBlesse) == ActionCombat.SOIGNER,
                    "le soin doit etre propose quand il est possible");

            Paladin paladinConsole = new Paladin("ConsolePaladin");
            paladinConsole.subirDegats(20, true);
            System.setIn(new ByteArrayInputStream("3\n".getBytes(StandardCharsets.UTF_8)));
            SelecteurActionConsole selecteurPaladin = new SelecteurActionConsole(new Clavier());
            verifier(selecteurPaladin.choisirAction(paladinConsole) == ActionCombat.COMPETENCE_SPECIALE,
                    "la console propose le Soin sacre du Paladin");
            Competence choisiePaladin = selecteurPaladin.choisirCompetence(paladinConsole);
            verifier(choisiePaladin != null && "Soin sacré".equals(choisiePaladin.getNom()),
                    "la console retourne bien la competence signature du Paladin");
        } finally {
            System.setIn(entreeOriginale);
        }

        System.out.println("OK - selecteur console et actions possibles");
    }

    /**
     * Vérifie les quatre compétences signature de la phase 6 : mana, cooldown,
     * effet exact sur les PV, refus sans ressource et réutilisation après
     * plusieurs tours de combat.
     */
    private static void testCompetencesPhase6() {
        Personnage cible = new Guerrier("P6-Cible-Directe");

        Guerrier guerrier = new Guerrier("P6-Guerrier");
        int pvCible = cible.getPointsVie();
        int manaGuerrier = guerrier.getMana();
        int enduranceGuerrier = guerrier.getEndurance();
        guerrier.utiliserCompetenceSpeciale(cible);
        int degatsGuerrier = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                guerrier.getAttaqueTotale() + 8 - cible.getDefenseTotale());
        verifier(guerrier.getMana() == manaGuerrier - 6,
                "Coup puissant consomme 6 mana");
        verifier(guerrier.getEndurance() == enduranceGuerrier - 2,
                "Coup puissant conserve sa consommation d'endurance");
        verifier(cible.getPointsVie() == pvCible - degatsGuerrier,
                "Coup puissant inflige exactement " + degatsGuerrier + " degats");
        verifier(guerrier.getCompetenceSpeciale().getCooldownRestant() == 2,
                "Coup puissant declenche un cooldown de 2 tours");

        Mage mage = new Mage("P6-Mage");
        pvCible = cible.getPointsVie();
        int manaMage = mage.getMana();
        mage.utiliserCompetenceSpeciale(cible);
        int degatsMage = Math.max(ConstantesJeu.DEGATS_MINIMUM,
                mage.getAttaqueTotale() + 10 - cible.getDefenseTotale());
        verifier(mage.getMana() == manaMage - 6, "Boule de feu consomme 6 mana une seule fois");
        verifier(cible.getPointsVie() == pvCible - degatsMage,
                "Boule de feu inflige exactement " + degatsMage + " degats");
        verifier(mage.getCompetenceSpeciale().getCooldownRestant() == 3,
                "Boule de feu declenche un cooldown de 3 tours");

        Archer archer = new Archer("P6-Archer");
        pvCible = cible.getPointsVie();
        int manaArcher = archer.getMana();
        archer.utiliserCompetenceSpeciale(cible);
        int degatsArcher = archer.getCompetenceSpeciale().getPuissance() * 3;
        verifier(archer.getMana() == manaArcher - 5, "Tir multiple consomme 5 mana");
        verifier(cible.getPointsVie() == pvCible - degatsArcher,
                "Tir multiple applique 3 impacts, soit " + degatsArcher + " degats");
        verifier(archer.getCompetenceSpeciale().getCooldownRestant() == 2,
                "Tir multiple declenche un cooldown de 2 tours");

        Paladin paladin = new Paladin("P6-Paladin");
        paladin.subirDegats(40, true);
        int pvPaladin = paladin.getPointsVie();
        int manaPaladin = paladin.getMana();
        int foiPaladin = paladin.getFoi();
        pvCible = cible.getPointsVie();
        paladin.utiliserCompetenceSpeciale(cible);
        verifier(paladin.getPointsVie() == pvPaladin + 12,
                "Soin sacre rend exactement 12 PV au Paladin");
        verifier(paladin.getMana() == manaPaladin - 5, "Soin sacre consomme 5 mana");
        verifier(paladin.getFoi() == foiPaladin - 1, "Soin sacre consomme 1 foi");
        verifier(cible.getPointsVie() == pvCible, "Soin sacre ne blesse pas la cible");
        verifier(paladin.getCompetenceSpeciale().getCooldownRestant() == 3,
                "Soin sacre declenche un cooldown de 3 tours");
        verifier("Soin sacré".equals(paladin.getCompetenceSpeciale().getNom()),
                "la competence signature du Paladin est bien Soin sacre");

        System.out.println("OK - effets exacts des quatre competences signature");

        Personnage[] pauvres = {
                new Guerrier("P6-Guerrier-Pauvre"),
                new Mage("P6-Mage-Pauvre", 1),
                new Archer("P6-Archer-Pauvre"),
                new Paladin("P6-Paladin-Pauvre")
        };
        Personnage ciblePauvre = new Guerrier("P6-Cible-Pauvre");
        String[] nomsPauvres = {"Coup puissant", "Boule de feu", "Tir multiple", "Soin sacré"};
        for (int i = 0; i < pauvres.length; i++) {
            final Personnage porteur = pauvres[i];
            final Personnage cibleFinale = ciblePauvre;
            forcerMana(porteur, 0);
            Competence competence = porteur.getCompetenceSpeciale();
            int pvCibleAvant = ciblePauvre.getPointsVie();
            int pvPorteurAvant = porteur.getPointsVie();
            verifier(!porteur.peutUtiliserCompetence(competence),
                    nomsPauvres[i] + " refuse sans mana");
            doitEchouer(new Runnable() {
                @Override
                public void run() {
                    porteur.utiliserCompetenceSpeciale(cibleFinale);
                }
            }, nomsPauvres[i] + " leve une exception sans mana");
            verifier(porteur.getMana() == 0 && porteur.getMana() >= 0,
                    nomsPauvres[i] + " laisse un mana non negatif");
            verifier(ciblePauvre.getPointsVie() == pvCibleAvant,
                    nomsPauvres[i] + " refuse sans modifier les PV de la cible");
            verifier(porteur.getPointsVie() == pvPorteurAvant,
                    nomsPauvres[i] + " refuse sans se soigner");
        }
        System.out.println("OK - refus par mana insuffisant pour les quatre classes");

        Personnage[] acteurs = {
                new Guerrier("P6-Tour-Guerrier"),
                new Mage("P6-Tour-Mage"),
                new Archer("P6-Tour-Archer"),
                new Paladin("P6-Tour-Paladin")
        };
        String[] noms = {"Coup puissant", "Boule de feu", "Tir multiple", "Soin sacré"};
        for (int i = 0; i < acteurs.length; i++) {
            Personnage acteur = acteurs[i];
            Personnage adverse = new Guerrier("P6-Adverse-" + i);
            forcerPointsVie(adverse, 1000);
            if (acteur instanceof Paladin) {
                acteur.subirDegats(40, true);
            }
            Competence signature = acteur.getCompetenceSpeciale();
            int toursCooldown = signature.getCooldownTours();
            int manaInitial = acteur.getMana();

            Combat combat = new Combat(acteur, adverse,
                    new SelecteurFixe(ActionCombat.COMPETENCE_SPECIALE),
                    new SelecteurFixe(ActionCombat.DEFENDRE), new Hasard(200 + i));
            combat.initialiser();

            List<String> lignes = combat.jouerTour(ActionCombat.COMPETENCE_SPECIALE, null);
            verifier(lignes.size() == 1 && lignes.get(0).contains(" utilise " + noms[i]),
                    noms[i] + " apparait dans le journal du combat");
            verifier(acteur.getMana() == manaInitial - signature.getCoutMana(),
                    noms[i] + " deduit le mana pendant un vrai tour");
            verifier(signature.getCooldownRestant() == toursCooldown,
                    noms[i] + " garde son cooldown complet juste apres usage");
            combat.jouerTour(ActionCombat.DEFENDRE, null);
            verifier(combat.getNombreTours() == 2 && combat.estTourPremier(),
                    noms[i] + " respecte l'alternance des tours");

            final Combat combatRefus = combat;
            int toursAvantRefus = combat.getNombreTours();
            int manaAvantRefus = acteur.getMana();
            int pvCibleAvantRefus = adverse.getPointsVie();
            doitEchouer(new Runnable() {
                @Override
                public void run() {
                    combatRefus.jouerTour(ActionCombat.COMPETENCE_SPECIALE, null);
                }
            }, noms[i] + " est refuse pendant le cooldown");
            verifier(combat.getNombreTours() == toursAvantRefus,
                    noms[i] + " en cooldown ne consomme pas de tour");
            verifier(acteur.getMana() == manaAvantRefus,
                    noms[i] + " en cooldown ne consomme pas de mana");
            verifier(adverse.getPointsVie() == pvCibleAvantRefus,
                    noms[i] + " en cooldown ne modifie pas les PV");

            for (int tour = 0; tour < toursCooldown; tour++) {
                combat.jouerTour(ActionCombat.ATTAQUER, null);
                verifier(signature.getCooldownRestant() == toursCooldown - 1 - tour,
                        noms[i] + " : le cooldown baisse d'exactement un tour");
                combat.jouerTour(ActionCombat.DEFENDRE, null);
                verifier(signature.getCooldownRestant() == toursCooldown - 1 - tour,
                        noms[i] + " : le tour adverse ne rebaisse pas le cooldown");
            }
            verifier(!signature.estEnCooldown(), noms[i] + " redevient disponible apres son cooldown");

            int manaAvantReuse = acteur.getMana();
            int pvCibleAvantReuse = adverse.getPointsVie();
            int pvActeurAvantReuse = acteur.getPointsVie();
            combat.jouerTour(ActionCombat.COMPETENCE_SPECIALE, null);
            verifier(acteur.getMana() == manaAvantReuse - signature.getCoutMana(),
                    noms[i] + " consomme a nouveau du mana apres le cooldown");
            verifier(signature.getCooldownRestant() == toursCooldown,
                    noms[i] + " redeclenche son cooldown apres réutilisation");
            if (acteur instanceof Paladin) {
                verifier(acteur.getPointsVie() > pvActeurAvantReuse,
                        "Soin sacre soigne a nouveau apres le cooldown");
            } else {
                verifier(adverse.getPointsVie() < pvCibleAvantReuse,
                        noms[i] + " blesse a nouveau apres le cooldown");
            }
        }
        System.out.println("OK - cooldowns, tours de combat et réutilisation des competences");
    }

    /** Force la réserve de mana pour tester les refus deterministes. */
    private static void forcerMana(Personnage personnage, int valeur) {
        try {
            Class<?> type = personnage instanceof Mage ? PersonnageMagique.class : Personnage.class;
            Field champ = type.getDeclaredField("mana");
            champ.setAccessible(true);
            champ.setInt(personnage, valeur);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    /** Force les PV d'une cible pour enchaîner plusieurs tours sans victoire. */
    private static void forcerPointsVie(Personnage personnage, int valeur) {
        try {
            Field champMax = Personnage.class.getDeclaredField("pointsVieMax");
            champMax.setAccessible(true);
            champMax.setInt(personnage, valeur);
            Field champ = Personnage.class.getDeclaredField("pointsVie");
            champ.setAccessible(true);
            champ.setInt(personnage, valeur);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    /** Verifie une condition et compte la verification. */
    private static void verifier(boolean condition, String message) {
        nombreTests++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Verifie qu'une operation leve une exception metier. */
    private static void doitEchouer(Runnable action, String message) {
        nombreTests++;
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException e) {
            // Exception attendue.
        } catch (IllegalStateException e) {
            // Exception attendue.
        }
    }
}
