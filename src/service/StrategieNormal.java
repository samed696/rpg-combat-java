package service;

import model.ActionCombat;
import model.DifficulteIA;
import util.Hasard;

/**
 * Difficulté Normal : l'IA surveille ses PV, son mana et ceux de l'adversaire.
 *
 * <p>Elle se soigne quand elle est gravement blessée, se défend quand elle ne
 * peut pas se soigner, puis compare l'effet de la compétence signature à celui
 * d'une attaque normale. Elle conserve un minimum de mana pour ne pas gaspiller
 * sa ressource.</p>
 */
final class StrategieNormal extends StrategieAbstraite {

    private static final int SEUIL_SOIN = 40;
    private static final int SEUIL_DEFENSE = 25;
    private static final int RESERVE_MANA = 30;
    private static final int PV_FINITION = 25;
    private static final int SEUIL_SOIN_SIGNATURE = 75;

    StrategieNormal(Hasard hasard) {
        super(hasard, DifficulteIA.NORMAL);
    }

    @Override
    public ActionCombat choisirAction(ContexteDecision contexte) {
        if (contexte == null) {
            throw new IllegalArgumentException("Le contexte est obligatoire.");
        }

        if (contexte.isSoinDisponible() && contexte.getPourcentagePVActeur() <= SEUIL_SOIN) {
            return ActionCombat.SOIGNER;
        }
        if (contexte.getPourcentagePVActeur() <= SEUIL_DEFENSE) {
            return ActionCombat.DEFENDRE;
        }

        // Ne pas dépenser une compétence quand une attaque suffit à finir.
        if (contexte.getPourcentagePVAdversaire() <= PV_FINITION
                && contexte.getPvAdversaire() <= contexte.getDegatsAttaqueEstimes()) {
            return ActionCombat.ATTAQUER;
        }

        if (specialeRentable(contexte)) {
            return ActionCombat.COMPETENCE_SPECIALE;
        }
        return ActionCombat.ATTAQUER;
    }

    private boolean specialeRentable(ContexteDecision contexte) {
        if (!contexte.peutUtiliserSpecial()
                || !ressourceSecondaireSuffisante(contexte)
                || contexte.getPourcentageMana() < RESERVE_MANA) {
            return false;
        }
        if (contexte.estSpecialSoin()) {
            return contexte.getPourcentagePVActeur() <= SEUIL_SOIN_SIGNATURE
                    && contexte.getSoinSpecialEstime() > 0;
        }
        return contexte.getDegatsSpecialEstimes() > contexte.getDegatsAttaqueEstimes();
    }
}
