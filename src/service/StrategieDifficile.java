package service;

import model.ActionCombat;
import model.DifficulteIA;
import util.Hasard;

/**
 * Difficulté Difficile : analyse complète et gestion active des ressources.
 *
 * <p>Cette stratégie compare les effets des actions, surveille la menace
 * adverse, tient compte du comportement observé depuis le tour précédent
 * (attaque subie, défense ou soin adverse) et garde une réserve de mana. Elle
 * ne propose que des actions que le sélecteur pourra réellement jouer.</p>
 */
final class StrategieDifficile extends StrategieAbstraite {

    private static final int SEUIL_SOIN_URGENT = 35;
    private static final int SEUIL_SOIN_EFFICACE = 60;
    private static final int SEUIL_DEFENSE = 40;
    private static final int MARGE_MANA = 10;
    private static final int SEUIL_SOIN_SIGNATURE = 80;
    private static final int FACTEUR_ADVERSAIRE_RESISTANT = 4;

    StrategieDifficile(Hasard hasard) {
        super(hasard, DifficulteIA.DIFFICILE);
    }

    @Override
    public ActionCombat choisirAction(ContexteDecision contexte) {
        if (contexte == null) {
            throw new IllegalArgumentException("Le contexte est obligatoire.");
        }

        if (contexte.isSoinDisponible() && contexte.getPourcentagePVActeur() <= SEUIL_SOIN_URGENT) {
            return ActionCombat.SOIGNER;
        }
        if (contexte.isSoinDisponible() && contexte.getPourcentagePVActeur() <= SEUIL_SOIN_EFFICACE
                && contexte.getSoinSimpleEstime() >= contexte.getPvActeurMax() - contexte.getPvActeur()) {
            return ActionCombat.SOIGNER;
        }

        if (contexte.getPourcentagePVActeur() <= SEUIL_DEFENSE) {
            boolean attaqueAdverseProbable = contexte.isAdversaireVientDattaquer()
                    && !contexte.isAdversaireEnDefense();
            boolean menaceFatale = contexte.getMenaceAdversaireEstimee() >= contexte.getPvActeur();
            if (attaqueAdverseProbable || menaceFatale) {
                return ActionCombat.DEFENDRE;
            }
        }

        // Une attaque normale qui suffit à terminer le combat conserve le mana.
        if (contexte.getAdversaire() != null
                && contexte.getPvAdversaire() <= contexte.getDegatsAttaqueEstimes()) {
            return ActionCombat.ATTAQUER;
        }

        if (contexte.isAdversaireEnDefense()
                && !contexte.estSpecialSoin()
                && contexte.peutUtiliserSpecial()
                && ressourceSecondaireSuffisante(contexte)) {
            return ActionCombat.COMPETENCE_SPECIALE;
        }

        if (contexte.isAdversaireVientDeSeSoigner()
                && !contexte.estSpecialSoin()
                && specialeRentable(contexte)) {
            return ActionCombat.COMPETENCE_SPECIALE;
        }

        if (specialeRentable(contexte)) {
            return ActionCombat.COMPETENCE_SPECIALE;
        }
        return ActionCombat.ATTAQUER;
    }

    private boolean specialeRentable(ContexteDecision contexte) {
        if (!contexte.peutUtiliserSpecial()
                || !ressourceSecondaireSuffisante(contexte)
                || !manaAvecReserve(contexte)) {
            return false;
        }
        if (contexte.estSpecialSoin()) {
            return contexte.getPourcentagePVActeur() <= SEUIL_SOIN_SIGNATURE
                    && contexte.getSoinSpecialEstime() > 0;
        }
        if (contexte.getDegatsSpecialEstimes() <= contexte.getDegatsAttaqueEstimes()) {
            return false;
        }
        boolean adversaireResistant = contexte.getPvAdversaire()
                >= contexte.getDegatsAttaqueEstimes() * FACTEUR_ADVERSAIRE_RESISTANT;
        boolean acteurSolide = contexte.getPourcentagePVActeur() >= SEUIL_DEFENSE;
        return adversaireResistant || acteurSolide;
    }

    private boolean manaAvecReserve(ContexteDecision contexte) {
        int cout = contexte.getCoutManaSpecial();
        if (contexte.getManaMax() <= 0 || cout <= 0) {
            return contexte.getMana() >= cout;
        }
        int pourcentageRequis = cout * 100 / contexte.getManaMax() + MARGE_MANA;
        return contexte.getPourcentageMana() >= pourcentageRequis;
    }
}
