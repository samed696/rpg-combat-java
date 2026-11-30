package util;

/**
 * Constantes globales du jeu.
 *
 * <p>Regrouper les valeurs ici évite les "magic numbers" dans les classes métier.
 * Classe utilitaire : constructeur privé, aucun état.</p>
 */
public final class ConstantesJeu {

    /** Statistiques de départ d'un personnage générique. */
    public static final int POINTS_VIE_DE_BASE = 100;
    public static final int FORCE_DE_BASE = 10;
    public static final int DEFENSE_DE_BASE = 5;
    public static final int ENDURANCE_DE_BASE = 6;
    /** Réserve de mana des classes qui n'ont pas de réserve magique dédiée. */
    public static final int MANA_DE_BASE = 20;
    public static final int NIVEAU_INITIAL = 1;
    public static final int EXPERIENCE_INITIALE = 0;
    public static final String ARME_PAR_DEFAUT = "Mains nues";

    /** Règles de calcul des dégâts. */
    public static final int DEGATS_MINIMUM = 1;
    public static final int BONUS_HASARD_MAX = 4;
    public static final int BONUS_DEFENSE = 3;
    public static final int REGEN_ENDURANCE = 2;

    /** Règles d'expérience et de montée de niveau. */
    public static final int EXPERIENCE_DE_BASE = 50;
    public static final int EXPERIENCE_PAR_NIVEAU_ENNEMI = 10;
    public static final int SEUIL_EXPERIENCE_DE_BASE = 100;
    public static final int SEUIL_EXPERIENCE_PAR_NIVEAU = 50;
    public static final int GAIN_PV_MAX = 5;
    public static final int GAIN_FORCE = 2;
    public static final int GAIN_DEFENSE = 1;

    private ConstantesJeu() {
        throw new AssertionError("Classe utilitaire : instanciation interdite.");
    }
}
