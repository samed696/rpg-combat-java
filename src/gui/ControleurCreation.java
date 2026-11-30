package gui;

import java.util.ArrayList;
import java.util.List;

import interfaces.Magique;
import model.Arme;
import model.Competence;
import model.Paladin;
import model.Personnage;
import model.TypePersonnage;
import service.FabriquePersonnage;
import util.Validateurs;

/**
 * Contrôleur (MVC) de l'écran de création de personnage.
 *
 * <p>Il est le seul à dialogues avec le modèle : il utilise
 * {@link FabriquePersonnage}, les classes du package {@code model} et
 * {@link Validateurs}. Les statistiques affichées sont lues sur un vrai
 * {@link Personnage} temporaire, donc aucune règle métier n'est dupliquée
 * dans l'interface graphique.</p>
 */
public final class ControleurCreation {

    /** Limite de saisie des bonus d'arme, identique à celle de la console. */
    public static final int BONUS_ARME_MAX = 200;

    /** Armes prédéfinies proposées par la console, réutilisées telles quelles. */
    public static final Arme[] ARMES_PREDEFINIES = {
        new Arme("Epee longue", 5, 1),
        new Arme("Arc renforce", 4, 0),
        new Arme("Baton runique", 2, 3)
    };

    /** Libellé de l'option qui conserve l'arme fournie par la fabrique. */
    public static final String CONSERVER_ARME = "Conserver l'arme de la classe";
    public static final String ARME_PERSONNALISEE = "Arme personnalisee...";

    /**
     * Toutes les armes proposées sous forme de cartes : celle de la classe, les
     * trois armes prédéfinies de la console et l'arme personnalisée.
     */
    public static final Arme[] ARMES_CARTES = {
        null,
        ARMES_PREDEFINIES[0],
        ARMES_PREDEFINIES[1],
        ARMES_PREDEFINIES[2],
        null
    };

    /** Récepteur des mises à jour de l'aperçu. */
    public interface Observateur {
        void apercuModifie(ApercuCreation apercu);
    }

    private final Observateur observateur;
    private String nom = "";
    private TypePersonnage type = TypePersonnage.GUERRIER;
    private Arme armeChoisie;
    private ApercuCreation apercu;

    /**
     * @param observateur vue à prévenir après chaque modification, ou {@code null}
     */
    public ControleurCreation(Observateur observateur) {
        this.observateur = observateur;
        this.apercu = construireApercu();
    }

    /** @param nom nom saisi par le joueur (peut être vide pendant la saisie) */
    public void definirNom(String nom) {
        this.nom = (nom == null) ? "" : nom.trim();
        notifier();
    }

    /** Change la classe et revient à l'arme fournie par la fabrique. */
    public void definirType(TypePersonnage type) {
        if (type == null) {
            throw new IllegalArgumentException("Le type de personnage est obligatoire.");
        }
        this.type = type;
        this.armeChoisie = null;
        notifier();
    }

    /** Conserve l'arme par défaut créée par la fabrique. */
    public void conserverArmeDeClasse() {
        this.armeChoisie = null;
        notifier();
    }

    /**
     * Équipe une arme prédéfinie.
     *
     * @param index index dans {@link #ARMES_PREDEFINIES}
     */
    public void definirArmePredefinie(int index) {
        if (index < 0 || index >= ARMES_PREDEFINIES.length) {
            throw new IllegalArgumentException("Index d'arme invalide : " + index);
        }
        this.armeChoisie = ARMES_PREDEFINIES[index];
        notifier();
    }

    /**
     * Construit une arme personnalisée via le constructeur du modèle.
     *
     * @param nom        nom de l'arme
     * @param attaque    bonus d'attaque
     * @param defense    bonus de défense
     * @throws IllegalArgumentException si une valeur est invalide
     */
    public void definirArmePersonnalisee(String nomArme, int attaque, int defense) {
        String nomValide = Validateurs.texteObligatoire(nomArme);
        Validateurs.entierEntre(attaque, 0, BONUS_ARME_MAX);
        Validateurs.entierEntre(defense, 0, BONUS_ARME_MAX);
        this.armeChoisie = new Arme(nomValide, attaque, defense);
        notifier();
    }

    /**
     * @param index index dans {@link #ARMES_CARTES}
     * @return vraie arme de la carte, ou {@code null} pour l'arme de classe
     */
    public Arme armePourCarte(int index) {
        if (index == 0) {
            return FabriquePersonnage.creer(type, "Apercu").getArme();
        }
        if (index == ARMES_CARTES.length - 1 && armeChoisie != null
                && armeChoisie.getBonusAttaque() == 0
                && armeChoisie.getBonusDefense() == 0) {
            return armeChoisie;
        }
        return ARMES_CARTES[index];
    }

    /** @return index de la carte d'arme actuellement sélectionnée */
    public int getIndexArme() {
        if (armeChoisie == null) {
            return 0;
        }
        for (int i = 0; i < ARMES_PREDEFINIES.length; i++) {
            if (armeChoisie.getNom().equals(ARMES_PREDEFINIES[i].getNom())
                    && armeChoisie.getBonusAttaque() == ARMES_PREDEFINIES[i].getBonusAttaque()
                    && armeChoisie.getBonusDefense() == ARMES_PREDEFINIES[i].getBonusDefense()) {
                return i + 1;
            }
        }
        return ARMES_CARTES.length - 1;
    }

    /** @return aperçu courant, non modifiable */
    public ApercuCreation getApercu() {
        return apercu;
    }

    /**
     * Crée le personnage définitif en utilisant la fabrique et les validations
     * partagées. Le personnage d'aperçu n'est jamais utilisé directement.
     *
     * @return personnage prêt à être confié au joueur
     */
    public Personnage validerCreation() {
        String nomValide = Validateurs.texteObligatoire(nom);
        Personnage personnage = FabriquePersonnage.creer(type, nomValide);
        if (armeChoisie != null) {
            personnage.equiperArme(armeChoisie);
        }
        return personnage;
    }

    private void notifier() {
        apercu = construireApercu();
        if (observateur != null) {
            observateur.apercuModifie(apercu);
        }
    }

    private ApercuCreation construireApercu() {
        String nomApercu = nom.isEmpty() ? "Apercu" : nom;
        Personnage modele = FabriquePersonnage.creer(type, nomApercu);
        if (armeChoisie != null) {
            modele.equiperArme(armeChoisie);
        }

        StringBuilder ressource = new StringBuilder();
        if (modele instanceof Magique) {
            Magique magique = (Magique) modele;
            ressource.append("Mana ").append(magique.getMana())
                    .append(" / ").append(magique.getManaMax());
        } else if (modele instanceof Paladin) {
            Paladin paladin = (Paladin) modele;
            ressource.append("Foi ").append(paladin.getFoi())
                    .append(" / ").append(paladin.getFoiMax());
        } else {
            ressource.append("Endurance ").append(modele.getEndurance())
                    .append(" / ").append(modele.getEnduranceMax());
        }

        List<String> competences = new ArrayList<String>();
        for (Competence competence : modele.getCompetences()) {
            StringBuilder ligne = new StringBuilder();
            ligne.append(competence.getNom())
                    .append(" — puiss. ").append(competence.getPuissance())
                    .append(", cout ").append(competence.getCout())
                    .append(" ").append(competence.getTypeRessource())
                    .append(", ").append(competence.getUtilisationsMax()).append(" usages");
            if (competence.estSoin()) {
                ligne.append(" (soin)");
            }
            competences.add(ligne.toString());
        }

        return new ApercuCreation(
                nom,
                modele.getClasse(),
                descriptionClasse(type),
                imageClasse(type),
                modele.getArme().toString(),
                modele.getPointsVie(),
                modele.getPointsVieMax(),
                modele.getAttaqueTotale(),
                modele.getDefenseTotale(),
                ressource.toString(),
                competences,
                !nom.isEmpty());
    }

    private static String descriptionClasse(TypePersonnage type) {
        switch (type) {
            case GUERRIER:
                return "Maître du corps à corps. Robustesse et coups puissants.";
            case MAGE:
                return "Lanceur de sorts. Mana, boule de feu et soin magique.";
            case ARCHER:
                return "Combattant à distance. Précision qui ignore la défense.";
            case PALADIN:
                return "Guerrier sacré. Bonus sacré, foi et prière de soin.";
            default:
                return "";
        }
    }

    private static String imageClasse(TypePersonnage type) {
        switch (type) {
            case GUERRIER:
                return "classe_guerrier.png";
            case MAGE:
                return "classe_mage.png";
            case ARCHER:
                return "classe_archer.png";
            case PALADIN:
                return "classe_paladin.png";
            default:
                return "";
        }
    }
}
