package service;

import interfaces.Soignable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import model.Competence;
import model.Paladin;
import model.Personnage;
import util.ConstantesJeu;

/**
 * Photographie immuable de l'état du combat au moment où l'IA doit décider.
 *
 * <p>Le contrat {@code SelecteurAction} ne fournit que le personnage qui joue.
 * Ce contexte complète ce contrat avec les informations que la stratégie
 * doit analyser : PV des deux combattants et leurs pourcentages, mana,
 * endurance, foi, disponibilité de la compétence signature, cooldown, usages
 * restants et effets probables des actions.</p>
 *
 * <p>Aucune règle de jeu n'est réécrite ici : les dégâts annoncés sont des
 * estimations utilisées uniquement pour comparer deux choix. L'application
 * réelle des actions reste la responsabilité exclusive de {@code Combat}.</p>
 */
public final class ContexteDecision {

    private final Personnage acteur;
    private final Personnage adversaire;
    private final int pvActeur;
    private final int pvActeurMax;
    private final int pvAdversaire;
    private final int pvAdversaireMax;
    private final int mana;
    private final int manaMax;
    private final int endurance;
    private final int enduranceMax;
    private final int foi;
    private final int foiMax;
    private final Competence competenceSpeciale;
    private final boolean soinDisponible;
    private final boolean adversaireEnDefense;
    private final boolean adversaireVientDattaquer;
    private final boolean adversaireVientDeSeSoigner;
    private final int tour;

    /**
     * Construit un contexte à partir des deux combattants et de leur état au
     * tour précédent, mémorisé par le sélecteur stratégique.
     *
     * @param acteur                 personnage qui doit jouer
     * @param adversaire             adversaire observé, ou {@code null}
     * @param pvActeurPrecedent      PV de l'acteur au tour précédent, ou -1
     * @param pvAdversairePrecedent  PV de l'adversaire au tour précédent, ou -1
     * @param tour                   numéro de décision IA depuis la création du sélecteur
     */
    public ContexteDecision(Personnage acteur, Personnage adversaire,
                            int pvActeurPrecedent, int pvAdversairePrecedent, int tour) {
        if (acteur == null) {
            throw new IllegalArgumentException("L'acteur est obligatoire.");
        }
        this.acteur = acteur;
        this.adversaire = adversaire;
        this.pvActeur = acteur.getPointsVie();
        this.pvActeurMax = acteur.getPointsVieMax();
        this.mana = acteur.getMana();
        this.manaMax = acteur.getManaMax();
        this.endurance = acteur.getEndurance();
        this.enduranceMax = acteur.getEnduranceMax();
        if (acteur instanceof Paladin) {
            Paladin paladin = (Paladin) acteur;
            this.foi = paladin.getFoi();
            this.foiMax = paladin.getFoiMax();
        } else {
            this.foi = 0;
            this.foiMax = 0;
        }
        this.competenceSpeciale = acteur.getCompetenceSpeciale();
        this.soinDisponible = acteur instanceof Soignable
                && ((Soignable) acteur).peutSoigner(acteur);
        this.adversaireEnDefense = adversaire != null && adversaire.isEnDefense();
        this.adversaireVientDattaquer = pvActeurPrecedent >= 0 && pvActeur < pvActeurPrecedent;
        this.adversaireVientDeSeSoigner = pvAdversairePrecedent >= 0 && adversaire != null
                && adversaire.getPointsVie() > pvAdversairePrecedent;
        this.pvAdversaire = adversaire == null ? 0 : adversaire.getPointsVie();
        this.pvAdversaireMax = adversaire == null ? 0 : adversaire.getPointsVieMax();
        this.tour = tour;
    }

    public Personnage getActeur() {
        return acteur;
    }

    public Personnage getAdversaire() {
        return adversaire;
    }

    public int getPvActeur() {
        return pvActeur;
    }

    public int getPvActeurMax() {
        return pvActeurMax;
    }

    public int getPvAdversaire() {
        return pvAdversaire;
    }

    public int getPvAdversaireMax() {
        return pvAdversaireMax;
    }

    public int getMana() {
        return mana;
    }

    public int getManaMax() {
        return manaMax;
    }

    public int getEndurance() {
        return endurance;
    }

    public int getEnduranceMax() {
        return enduranceMax;
    }

    public int getFoi() {
        return foi;
    }

    public int getFoiMax() {
        return foiMax;
    }

    public int getTour() {
        return tour;
    }

    /** @return pourcentage de PV restants de l'acteur, entre 0 et 100 */
    public int getPourcentagePVActeur() {
        return pourcentage(pvActeur, pvActeurMax);
    }

    /** @return pourcentage de PV restants de l'adversaire, entre 0 et 100 */
    public int getPourcentagePVAdversaire() {
        return pourcentage(pvAdversaire, pvAdversaireMax);
    }

    /** @return pourcentage de mana restant, entre 0 et 100 */
    public int getPourcentageMana() {
        return pourcentage(mana, manaMax);
    }

    /** @return pourcentage d'endurance restante, entre 0 et 100 */
    public int getPourcentageEndurance() {
        return pourcentage(endurance, enduranceMax);
    }

    /** @return pourcentage de foi restante, entre 0 et 100 (0 pour les non-paladins) */
    public int getPourcentageFoi() {
        return pourcentage(foi, foiMax);
    }

    public boolean isSoinDisponible() {
        return soinDisponible;
    }

    public boolean isAdversaireEnDefense() {
        return adversaireEnDefense;
    }

    /** @return {@code true} si l'acteur a perdu des PV depuis la dernière décision IA */
    public boolean isAdversaireVientDattaquer() {
        return adversaireVientDattaquer;
    }

    /** @return {@code true} si l'adversaire a regagné des PV depuis la dernière décision IA */
    public boolean isAdversaireVientDeSeSoigner() {
        return adversaireVientDeSeSoigner;
    }

    public Competence getCompetenceSpeciale() {
        return competenceSpeciale;
    }

    /** @return {@code true} si la compétence signature est réellement utilisable maintenant */
    public boolean peutUtiliserSpecial() {
        return competenceSpeciale != null && acteur.peutUtiliserCompetence(competenceSpeciale);
    }

    /** @return {@code true} si la compétence signature rend des PV à son porteur */
    public boolean estSpecialSoin() {
        return competenceSpeciale != null && competenceSpeciale.estSoin();
    }

    public int getCoutManaSpecial() {
        return competenceSpeciale == null ? 0 : competenceSpeciale.getCoutMana();
    }

    public int getCoutRessourceSpecial() {
        return competenceSpeciale == null ? 0 : competenceSpeciale.getCout();
    }

    public int getPuissanceSpecial() {
        return competenceSpeciale == null ? 0 : competenceSpeciale.getPuissance();
    }

    public int getUtilisationsRestantesSpecial() {
        return competenceSpeciale == null ? 0 : competenceSpeciale.getUtilisationsRestantes();
    }

    public int getCooldownRestantSpecial() {
        return competenceSpeciale == null ? 0 : competenceSpeciale.getCooldownRestant();
    }

    /**
     * @return dégâts probables d'une attaque normale, calculés avec la moitié du
     *         bonus aléatoire maximum afin de rester déterministe
     */
    public int getDegatsAttaqueEstimes() {
        if (adversaire == null) {
            return 0;
        }
        int bonusMoyen = ConstantesJeu.BONUS_HASARD_MAX / 2;
        return estimerDegats(acteur.getAttaqueTotale() + bonusMoyen, false);
    }

    /**
     * @return dégâts probables de la compétence signature. Les attaques
     *         multi-impacts sont reconnues par leur libellé afin de refléter
     *         leur effet réel sans modifier la compétence ni le moteur.
     */
    public int getDegatsSpecialEstimes() {
        if (competenceSpeciale == null || competenceSpeciale.estSoin() || adversaire == null) {
            return 0;
        }
        if (estAttaqueMultiImpact()) {
            return competenceSpeciale.getPuissance() * 3;
        }
        return estimerDegats(acteur.getAttaqueTotale() + competenceSpeciale.getPuissance(), false);
    }

    /** @return soin probable apporté par la compétence signature, borné par les PV manquants */
    public int getSoinSpecialEstime() {
        if (!estSpecialSoin()) {
            return 0;
        }
        return Math.min(competenceSpeciale.getPuissance(), pvActeurMax - pvActeur);
    }

    /** @return soin probable apporté par l'action SOIGNER classique */
    public int getSoinSimpleEstime() {
        int meilleurSoin = 0;
        List<Competence> competences = new ArrayList<Competence>(acteur.getCompetences());
        for (Competence competence : competences) {
            if (competence.estSoin() && competence != competenceSpeciale) {
                meilleurSoin = Math.max(meilleurSoin, competence.getPuissance());
            }
        }
        return Math.min(meilleurSoin, pvActeurMax - pvActeur);
    }

    /** @return dégâts probables infligés par l'adversaire lors de sa prochaine attaque */
    public int getMenaceAdversaireEstimee() {
        if (adversaire == null) {
            return 0;
        }
        int bonusMoyen = ConstantesJeu.BONUS_HASARD_MAX / 2;
        int defenseActeur = acteur.getDefenseTotale();
        int degats = adversaire.getAttaqueTotale() + bonusMoyen - defenseActeur;
        return Math.max(ConstantesJeu.DEGATS_MINIMUM, degats);
    }

    private boolean estAttaqueMultiImpact() {
        String nom = competenceSpeciale.getNom().toLowerCase(Locale.ROOT);
        return nom.contains("multiple");
    }

    private int estimerDegats(int degatsBruts, boolean ignoreDefense) {
        int defense = ignoreDefense ? 0 : adversaire.getDefenseTotale();
        int degats = degatsBruts - defense;
        if (degats < ConstantesJeu.DEGATS_MINIMUM) {
            return ConstantesJeu.DEGATS_MINIMUM;
        }
        return degats;
    }

    private static int pourcentage(int valeur, int maximum) {
        if (maximum <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, valeur * 100 / maximum));
    }
}
