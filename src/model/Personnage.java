package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import util.ConstantesJeu;
import util.Hasard;
import util.Validateurs;

/**
 * Classe abstraite de base de tous les combattants.
 *
 * <p><strong>Encapsulation :</strong> tous les attributs sont privés et modifiés
 * uniquement par des méthodes qui vérifient les règles du jeu.</p>
 *
 * <p><strong>Abstraction :</strong> cette classe définit ce qu'est un personnage
 * sans dire comment il attaque spécialement : {@code utiliserCompetenceSpeciale()}
 * et {@code calculerBonusClasse()} sont laissées aux sous-classes.</p>
 *
 * <p><strong>Template method :</strong> {@link #attaquer(Personnage)} est le point
 * d'entrée polymorphique du combat : chaque classe concrète la redéfinit et
 * délègue à {@link #attaquer(Personnage, Hasard)}, qui contient l'algorithme
 * commun et appelle le hook {@link #calculerBonusClasse()}. Le moteur lie son
 * {@link Hasard} injecté via {@link #definirHasardAttaque(Hasard)} juste avant
 * l'appel puis le libère : le hasard du combat reste donc utilisé, sans hasard
 * global ni duplication de la règle de dégâts.</p>
 *
 * <p><strong>Compétences :</strong> chaque personnage possède une réserve de
 * mana (une réserve dédiée pour {@code Mage}) et une compétence signature
 * soumise à coût en mana et cooldown. Les ressources historiques (endurance,
 * foi) restent consommées par les classes qui les utilisaient déjà.</p>
 */
public abstract class Personnage {

    private String nom;
    private int pointsVie;
    private int pointsVieMax;
    private int force;
    private int defense;
    private int niveau;
    private int experience;
    private int experienceSuivante;
    private int endurance;
    private int enduranceMax;
    /** Réserve de mana commune : les classes sans réserve magique dédiée l'utilisent aussi. */
    private int mana;
    private int manaMax;
    private Arme arme;
    private List<Competence> competences;
    private boolean enDefense;
    /** Générateur lié par le moteur pour l'attaque polymorphique en cours. */
    private Hasard hasardAttaque;

    /**
     * Constructeur de base avec statistiques génériques.
     *
     * @param nom nom du personnage
     */
    protected Personnage(String nom) {
        this(nom, ConstantesJeu.POINTS_VIE_DE_BASE, ConstantesJeu.FORCE_DE_BASE,
                ConstantesJeu.DEFENSE_DE_BASE, ConstantesJeu.ENDURANCE_DE_BASE);
    }

    /**
     * Constructeur complet (surcharge du précédent).
     *
     * @param nom          nom du personnage
     * @param pointsVieMax points de vie maximum
     * @param force        valeur d'attaque de base
     * @param defense      valeur de défense de base
     * @param enduranceMax endurance maximum
     */
    protected Personnage(String nom, int pointsVieMax, int force, int defense, int enduranceMax) {
        this.nom = Validateurs.texteObligatoire(nom);
        if (pointsVieMax < 1) {
            throw new IllegalArgumentException("Les points de vie maximum doivent etre positifs.");
        }
        if (force < 0) {
            throw new IllegalArgumentException("La force ne peut pas etre negative.");
        }
        if (defense < 0) {
            throw new IllegalArgumentException("La defense ne peut pas etre negative.");
        }
        if (enduranceMax < 0) {
            throw new IllegalArgumentException("L'endurance ne peut pas etre negative.");
        }
        this.pointsVieMax = pointsVieMax;
        this.pointsVie = pointsVieMax;
        this.force = force;
        this.defense = defense;
        this.niveau = ConstantesJeu.NIVEAU_INITIAL;
        this.experience = ConstantesJeu.EXPERIENCE_INITIALE;
        this.experienceSuivante = ConstantesJeu.SEUIL_EXPERIENCE_DE_BASE;
        this.enduranceMax = enduranceMax;
        this.endurance = enduranceMax;
        this.manaMax = ConstantesJeu.MANA_DE_BASE;
        this.mana = manaMax;
        this.arme = new Arme(ConstantesJeu.ARME_PAR_DEFAUT);
        this.competences = new ArrayList<Competence>();
        this.enDefense = false;
    }

    /** @return nom métier de la classe concrète (ex. "Guerrier") */
    public abstract String getClasse();

    /**
     * Hook de polymorphisme : chaque sous-classe apporte son bonus propre.
     *
     * @return bonus d'attaque propre à la classe
     */
    protected abstract int calculerBonusClasse();

    /**
     * Attaque spéciale propre à chaque sous-classe.
     *
     * @param cible cible de l'attaque
     */
    public abstract void utiliserCompetenceSpeciale(Personnage cible);

    /**
     * Compétence d'attaque caractéristique de la classe concrète.
     *
     * <p>Cette abstraction permet au moteur de combat de vérifier les
     * ressources de la compétence réellement utilisée par
     * {@link #utiliserCompetenceSpeciale(Personnage)} sans connaître la classe
     * concrète : Guerrier, Mage, Archer et Paladin fournissent leur propre
     * réponse par polymorphisme.</p>
     *
     * @return compétence spéciale de la classe, ou {@code null} si elle est absente
     */
    public abstract Competence getCompetenceSpeciale();

    /**
     * Attaque normale avec le hasard du jeu.
     *
     * <p>Cette surcharge est le point d'entrée du dispatch dynamique : elle est
     * redéfinie dans chaque classe concrète et délègue à
     * {@link #attaquer(Personnage, Hasard)}, elle-même redéfinie. Quand le moteur
     * a lié son générateur via {@link #definirHasardAttaque(Hasard)}, c'est ce
     * générateur injecté qui est transmis ; sinon un générateur local est créé
     * afin de préserver le comportement des appels directs.</p>
     *
     * @param cible personnage attaqué
     * @return dégâts réellement infligés
     */
    public int attaquer(Personnage cible) {
        Hasard hasard = hasardAttaque == null ? new Hasard() : hasardAttaque;
        return attaquer(cible, hasard);
    }

    /**
     * Lie ou retire le générateur aléatoire injecté par le moteur de combat.
     *
     * <p>Tant qu'un générateur est lié, {@link #attaquer(Personnage)} l'utilise
     * au lieu d'en créer un nouveau : les combats déterministes restent donc
     * reproductibles bien que le moteur appelle la surcharge sans argument.
     * Passer {@code null} rend la main à un générateur local pour les appels
     * directs, sans modifier la règle de dégâts.</p>
     *
     * @param hasard générateur du combat, ou {@code null} pour le retirer
     */
    public void definirHasardAttaque(Hasard hasard) {
        this.hasardAttaque = hasard;
    }

    /** @return générateur lié pour l'attaque en cours, ou {@code null} si aucun */
    public Hasard getHasardAttaque() {
        return hasardAttaque;
    }

    /**
     * Attaque normale : algorithme commun à tous les personnages.
     *
     * <p>Chaque classe concrète redéfinit cette surcharge pour transmettre le
     * {@link Hasard} reçu au calcul commun, sans recopier la règle de dégâts.</p>
     *
     * @param cible  personnage attaqué
     * @param hasard générateur aléatoire injecté (permet des tests déterministes)
     * @return dégâts réellement infligés
     */
    public int attaquer(Personnage cible, Hasard hasard) {
        if (cible == null) {
            throw new IllegalArgumentException("La cible est obligatoire.");
        }
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas attaquer.");
        }
        if (!cible.estVivant()) {
            throw new IllegalStateException("La cible est deja vaincue.");
        }
        int degatsBruts = getAttaqueTotale()
                + hasard.entre(0, ConstantesJeu.BONUS_HASARD_MAX);
        return cible.subirDegats(degatsBruts, false);
    }

    /**
     * Action de défense : active le bonus de défense pour la prochaine attaque reçue.
     */
    public void seDefendre() {
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas se defendre.");
        }
        this.enDefense = true;
    }

    /**
     * Subit des dégâts avec la défense normale.
     *
     * @param montant dégâts bruts
     * @return dégâts réellement subis
     */
    public int subirDegats(int montant) {
        return subirDegats(montant, false);
    }

    /**
     * Surcharge de {@link #subirDegats(int)} permettant d'ignorer la défense
     * (utilisée par certaines attaques spéciales).
     *
     * @param montant       dégâts bruts
     * @param ignoreDefense {@code true} pour ignorer la défense
     * @return dégâts réellement subis
     */
    public int subirDegats(int montant, boolean ignoreDefense) {
        if (montant < 0) {
            throw new IllegalArgumentException("Les degats ne peuvent pas etre negatifs.");
        }
        if (montant == 0 || !estVivant()) {
            return 0;
        }
        int defenseTotale = ignoreDefense ? 0 : getDefenseTotale();
        int degats = montant - defenseTotale;
        if (degats < ConstantesJeu.DEGATS_MINIMUM) {
            degats = ConstantesJeu.DEGATS_MINIMUM;
        }
        this.pointsVie = Math.max(0, this.pointsVie - degats);
        this.enDefense = false; // le bonus de defense est consommé par une attaque
        return degats;
    }

    /**
     * Soigne une cible sans jamais dépasser son maximum de points de vie.
     * Cette méthode centrale évite de dupliquer la règle dans Mage et Paladin.
     *
     * @param cible   personnage à soigner
     * @param montant montant de soin souhaité
     * @return points de vie réellement rendus
     */
    protected int appliquerSoin(Personnage cible, int montant) {
        if (cible == null) {
            throw new IllegalArgumentException("La cible du soin est obligatoire.");
        }
        if (montant < 0) {
            throw new IllegalArgumentException("Le soin ne peut pas etre negatif.");
        }
        if (montant == 0 || !cible.estVivant()) {
            return 0;
        }
        int avant = cible.pointsVie;
        cible.pointsVie = Math.min(cible.pointsVieMax, avant + montant);
        return cible.pointsVie - avant;
    }

    /** Consomme de l'endurance après vérification. */
    public void consommerEndurance(int montant) {
        if (montant < 0) {
            throw new IllegalArgumentException("La consommation ne peut pas etre negative.");
        }
        if (montant > endurance) {
            throw new IllegalStateException("Endurance insuffisante.");
        }
        this.endurance -= montant;
    }

    /** Régénère l'endurance à chaque tour, dans la limite du maximum. */
    public void regenererEndurance() {
        this.endurance = Math.min(enduranceMax, endurance + ConstantesJeu.REGEN_ENDURANCE);
    }

    /** @return mana actuel (jamais négatif) */
    public int getMana() {
        return mana;
    }

    /** @return mana maximum */
    public int getManaMax() {
        return manaMax;
    }

    /**
     * Consomme du mana après vérification : le mana ne peut jamais devenir négatif.
     *
     * @param montant quantité de mana à retirer
     */
    protected void consommerMana(int montant) {
        if (montant < 0) {
            throw new IllegalArgumentException("La consommation de mana ne peut pas etre negative.");
        }
        if (montant > mana) {
            throw new IllegalStateException("Mana insuffisant.");
        }
        this.mana -= montant;
    }

    /**
     * Prélève le coût en mana d'une compétence non magique. Pour une compétence
     * de type {@link TypeRessource#MANA}, le mana est déjà consommé par le sort
     * lui-même : il ne faut donc pas le déduire une seconde fois.
     *
     * @param competence compétence correctement utilisée
     */
    protected void consommerManaCompetence(Competence competence) {
        if (competence == null) {
            throw new IllegalArgumentException("La competence est obligatoire.");
        }
        if (competence.getTypeRessource() != TypeRessource.MANA) {
            consommerMana(competence.getCoutMana());
        }
    }

    /**
     * Vérifie qu'une compétence peut être lancée sur la cible fournie avant
     * toute consommation de ressource.
     *
     * @param cible      cible de la compétence
     * @param competence compétence à utiliser
     */
    protected void verifierUtilisationCompetence(Personnage cible, Competence competence) {
        if (!peutUtiliserCompetence(competence)) {
            throw new IllegalStateException("Competence indisponible : ressource, mana, usage ou cooldown.");
        }
        verifierCibleCompetence(cible);
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas utiliser de competence.");
        }
    }

    /** Vérifie que la cible d'une compétence est valide et encore vivante. */
    protected void verifierCibleCompetence(Personnage cible) {
        if (cible == null) {
            throw new IllegalArgumentException("La cible est obligatoire.");
        }
        if (!cible.estVivant()) {
            throw new IllegalStateException("La cible est deja vaincue.");
        }
    }

    /**
     * Vérifie les contraintes d'une compétence physique (ENDURANCE).
     * Les sous-classes magiques ou pieuses surchargent cette méthode.
     *
     * @param competence compétence à vérifier
     * @return {@code true} si la compétence est utilisable
     */
    protected boolean peutUtiliser(Competence competence) {
        if (competence == null) {
            throw new IllegalArgumentException("La competence est obligatoire.");
        }
        return competence.getTypeRessource() == TypeRessource.ENDURANCE
                && competence.peutEtreUtilisee(endurance);
    }

    /**
     * Version publique de la vérification des ressources, utilisée par le moteur
     * de combat. Elle délègue à {@link #peutUtiliser(Competence)} pour la
     * ressource historique, puis contrôle le mana et le cooldown. Le
     * polymorphisme reste donc préservé pour le mana et la foi.
     *
     * @param competence compétence à vérifier
     * @return {@code true} si la compétence est utilisable par ce personnage
     */
    public boolean peutUtiliserCompetence(Competence competence) {
        if (!peutUtiliser(competence)) {
            return false;
        }
        return competence.getTypeRessource() == TypeRessource.MANA
                || getMana() >= competence.getCoutMana();
    }

    /**
     * Ajoute de l'expérience et déclenche la montée de niveau si nécessaire.
     *
     * @param montant expérience gagnée
     * @return {@code true} si au moins un niveau a été gagné
     */
    public boolean ajouterExperience(int montant) {
        if (montant < 0) {
            throw new IllegalArgumentException("L'experience ne peut pas etre negative.");
        }
        this.experience += montant;
        return verifierNiveauSuivant();
    }

    /**
     * Applique autant de montées de niveau que le seuil d'expérience le permet.
     *
     * @return {@code true} si un niveau a été gagné
     */
    protected boolean verifierNiveauSuivant() {
        boolean aMonteDeNiveau = false;
        while (experience >= experienceSuivante) {
            experience -= experienceSuivante;
            niveau++;
            pointsVieMax += ConstantesJeu.GAIN_PV_MAX;
            force += ConstantesJeu.GAIN_FORCE;
            defense += ConstantesJeu.GAIN_DEFENSE;
            pointsVie = pointsVieMax;
            experienceSuivante = ConstantesJeu.SEUIL_EXPERIENCE_DE_BASE
                    + ConstantesJeu.SEUIL_EXPERIENCE_PAR_NIVEAU * (niveau - 1);
            aMonteDeNiveau = true;
        }
        return aMonteDeNiveau;
    }

    /** Remplace l'arme actuelle. */
    public void equiperArme(Arme arme) {
        if (arme == null) {
            throw new IllegalArgumentException("L'arme est obligatoire.");
        }
        this.arme = arme;
    }

    /**
     * Ajoute une compétence au personnage (utilisé par les sous-classes).
     *
     * @param competence compétence à ajouter
     */
    protected void ajouterCompetence(Competence competence) {
        if (competence == null) {
            throw new IllegalArgumentException("La competence est obligatoire.");
        }
        this.competences.add(competence);
    }

    /**
     * Recherche une compétence par son nom, sans distinction de casse.
     *
     * @param nom nom recherché
     * @return compétence trouvée ou {@code null}
     */
    protected Competence trouverCompetence(String nom) {
        if (nom == null) {
            return null;
        }
        for (Competence competence : competences) {
            if (competence.getNom().equalsIgnoreCase(nom)) {
                return competence;
            }
        }
        return null;
    }

    /**
     * Calcule et applique une attaque issue d'une compétence, sans aléatoire
     * afin que les dégâts spéciaux restent prévisibles et faciles à tester.
     *
     * @param cible       cible de la compétence
     * @param competence  compétence utilisée
     * @param ignoreDefense {@code true} pour ignorer la défense de la cible
     * @return dégâts infligés
     */
    protected int frapperAvecCompetence(Personnage cible, Competence competence, boolean ignoreDefense) {
        if (cible == null) {
            throw new IllegalArgumentException("La cible est obligatoire.");
        }
        if (competence == null) {
            throw new IllegalArgumentException("La competence est obligatoire.");
        }
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas attaquer.");
        }
        int degats = getAttaqueTotale() + competence.getPuissance();
        return cible.subirDegats(degats, ignoreDefense);
    }

    /**
     * Applique plusieurs impacts identiques d'une compétence, sans aléatoire,
     * en ignorant la défense de la cible. Utilisé par Tir multiple.
     *
     * @param cible          cible des impacts
     * @param competence     compétence utilisée
     * @param nombreImpacts  nombre d'impacts à appliquer
     * @return total des dégâts réellement infligés
     */
    protected int frapperPlusieursFoisAvecCompetence(Personnage cible, Competence competence,
                                                     int nombreImpacts) {
        if (competence == null) {
            throw new IllegalArgumentException("La competence est obligatoire.");
        }
        if (nombreImpacts < 1) {
            throw new IllegalArgumentException("Le nombre d'impacts doit etre positif.");
        }
        verifierCibleCompetence(cible);
        if (!estVivant()) {
            throw new IllegalStateException("Un personnage vaincu ne peut pas attaquer.");
        }
        int total = 0;
        for (int impact = 0; impact < nombreImpacts; impact++) {
            total += cible.subirDegats(competence.getPuissance(), true);
        }
        return total;
    }

    /**
     * Attaque réelle du personnage : force, bonus de classe polymorphe et arme.
     * Cette méthode est la seule source de vérité du calcul d'attaque : elle est
     * utilisée par les attaques normales, les compétences et l'aperçu de création.
     *
     * @return valeur d'attaque avant ajout du hasard
     */
    public int getAttaqueTotale() {
        int bonusArme = (arme == null) ? 0 : arme.getBonusAttaque();
        return force + calculerBonusClasse() + bonusArme;
    }

    /** @return endurance maximum, utile pour l'affichage des caractéristiques */
    public int getEnduranceMax() {
        return enduranceMax;
    }

    /** @return défense totale, incluant l'arme et la posture de défense */
    public int getDefenseTotale() {
        int bonusArme = (arme == null) ? 0 : arme.getBonusDefense();
        int bonusDefense = enDefense ? ConstantesJeu.BONUS_DEFENSE : 0;
        return defense + bonusArme + bonusDefense;
    }

    /** @return {@code true} si le personnage a encore des points de vie */
    public boolean estVivant() {
        return pointsVie > 0;
    }

    /**
     * Construit un résumé lisible des statistiques, sans affichage direct :
     * c'est la console qui décide où et quand l'afficher.
     *
     * @return statistiques formatées
     */
    public String getStatistiques() {
        StringBuilder resume = new StringBuilder();
        String ligne = System.lineSeparator();
        resume.append("Nom        : ").append(nom).append(ligne);
        resume.append("Classe     : ").append(getClasse()).append(ligne);
        resume.append("Niveau     : ").append(niveau).append(ligne);
        resume.append("Experience : ").append(experience).append(" / ").append(experienceSuivante).append(ligne);
        resume.append("PV         : ").append(pointsVie).append(" / ").append(pointsVieMax).append(ligne);
        resume.append("Attaque    : ").append(force).append(ligne);
        resume.append("Defense    : ").append(getDefenseTotale()).append(ligne);
        resume.append("Endurance  : ").append(endurance).append(" / ").append(enduranceMax).append(ligne);
        resume.append("Mana       : ").append(getMana()).append(" / ").append(getManaMax()).append(ligne);
        resume.append("Arme       : ").append(arme).append(ligne);
        resume.append("Competences : ");
        for (Competence competence : competences) {
            resume.append(ligne).append("  - ").append(competence);
        }
        return resume.toString();
    }

    public String getNom() {
        return nom;
    }

    public int getPointsVie() {
        return pointsVie;
    }

    public int getPointsVieMax() {
        return pointsVieMax;
    }

    public int getForce() {
        return force;
    }

    public int getDefense() {
        return defense;
    }

    public int getNiveau() {
        return niveau;
    }

    public int getExperience() {
        return experience;
    }

    public int getEndurance() {
        return endurance;
    }

    public Arme getArme() {
        return arme;
    }

    /**
     * @return liste non modifiable des compétences (encapsulation défensive)
     */
    public List<Competence> getCompetences() {
        return Collections.unmodifiableList(competences);
    }

    public boolean isEnDefense() {
        return enDefense;
    }

    @Override
    public String toString() {
        return getClasse() + " " + nom + " (niveau " + niveau + ", PV " + pointsVie + "/" + pointsVieMax + ")";
    }
}
