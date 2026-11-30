package gui;
import util.MusicPlayer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import model.DifficulteIA;
import model.Personnage;
import util.Hasard;

/**
 * Fenêtre principale de l'interface graphique.
 *
 * <p><strong>Vue principale + contrôleur de navigation (MVC) :</strong>
 * cette classe possède un {@link CardLayout} qui accueille le menu, la création
 * et le combat. Elle implémente {@link MenuPanel.MenuListener},
 * {@link NouvellePartiePanel.CreationListener} et
 * {@link CombatPanel.RetourListener}, et affiche les écrans réels de
 * statistiques et d'historique. Le personnage validé est conservé
 * dans {@link GameState}, puis la création enchaîne directement sur
 * {@link #afficherCombat()} : l'écran de combat est tour par tour et réutilise
 * le moteur {@code combat.Combat}.</p>
 *
 * <p>Aucune règle de jeu n'est présente ici : la version Console reste la
 * référence fonctionnelle et n'est pas modifiée.</p>
 */
public class MainFrame extends JFrame
        implements MenuPanel.MenuListener, NouvellePartiePanel.CreationListener,
        CombatPanel.RetourListener, StatistiquesPanel.RetourListener,
        HistoriquePanel.RetourListener {

    private static final long serialVersionUID = 1L;

    public static final String TITRE = "Jeu de Combat RPG";
    private static final String CARTE_MENU = "menu";
    private static final String CARTE_CREATION = "creation";
    private static final String CARTE_COMBAT = "combat";
    private static final String CARTE_STATISTIQUES = "statistiques";
    private static final String CARTE_HISTORIQUE = "historique";

    private final CardLayout cartes;
    private final JPanel conteneur;
    private final MenuPanel menuPanel;
    private final NouvellePartiePanel nouvellePartiePanel;
    private final StatistiquesPanel statistiquesPanel;
    private final HistoriquePanel historiquePanel;
    private final JLabel statut;
    private final GameState gameState;
    private ControleurCombat controleurCombat;
    private CombatPanel combatPanel;
    /** Personnage exact utilisé pour construire le combat affiché. */
    private Personnage personnageCombat;
    private Hasard hasardCombat = new Hasard();
    private final MusicPlayer musicPlayer = new MusicPlayer();
    /** Construit la fenêtre, la centre et prépare le premier écran. */
    public MainFrame() {
        super(TITRE);
        // Les styles UIManager sont posés avant la création des composants :
        // aucun delegate système ne peut alors réintroduire un fond blanc.
        Theme.installerStyleSwing();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(true);
        setMinimumSize(new Dimension(880, 600));
        Dimension available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().getSize();
        int largeur = Math.max(880, Math.min(1440, available.width - 80));
        int hauteur = Math.max(600, Math.min(900, available.height - 100));
        setSize(largeur, hauteur);
        getContentPane().setBackground(Theme.FOND);

        gameState = new GameState();
        cartes = new CardLayout();
        conteneur = new JPanel(cartes);
        conteneur.setBackground(Theme.FOND);

        menuPanel = new MenuPanel();
        menuPanel.setMenuListener(this);
        conteneur.add(menuPanel, CARTE_MENU);

        nouvellePartiePanel = new NouvellePartiePanel();
        nouvellePartiePanel.setCreationListener(this);
        conteneur.add(nouvellePartiePanel, CARTE_CREATION);

        statistiquesPanel = new StatistiquesPanel(gameState);
        statistiquesPanel.setRetourListener(this);
        conteneur.add(statistiquesPanel, CARTE_STATISTIQUES);

        historiquePanel = new HistoriquePanel(gameState);
        historiquePanel.setRetourListener(this);
        conteneur.add(historiquePanel, CARTE_HISTORIQUE);

        add(conteneur, BorderLayout.CENTER);

        statut = Theme.creerStatut("Bienvenue. Choisissez une action.");
        JPanel barreStatut = new JPanel(new BorderLayout());
        barreStatut.setBackground(new Color(6, 6, 10));
        barreStatut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, Theme.OR),
                BorderFactory.createEmptyBorder(1, 0, 1, 0)));
        barreStatut.add(statut, BorderLayout.CENTER);
        add(barreStatut, BorderLayout.SOUTH);

        BufferedImage icone = Theme.chargerImage("menu_icon_new.png");
        if (icone != null) {
            setIconImage(icone);
        }
        musicPlayer.play("resources/audio/game-music.mp3");

        setLocationRelativeTo(null);
    }

    /** Affiche le menu principal. */
    public void afficherMenu() {
        cartes.show(conteneur, CARTE_MENU);
    }

    /** Affiche l'écran de création de personnage. */
    public void afficherCreation() {
        cartes.show(conteneur, CARTE_CREATION);
    }

    /**
     * Affiche l'écran de combat en récupérant le personnage depuis GameState.
     *
     * <p>Un combat est reconstruit dès que le personnage validé n'est plus
     * celui qui a servi à créer l'écran affiché, même si le combat précédent
     * n'était pas terminé. Cela garantit que la classe, les statistiques et les
     * ressources vues à l'écran appartiennent toujours au dernier personnage
     * créé (un Paladin n'est jamais remplacé par un Guerrier oublié en mémoire).</p>
     */
    public void afficherCombat() {
        if (!gameState.aPersonnage()) {
            afficherMessage("Créez d'abord un personnage avant de combattre.");
            return;
        }
        if (!gameState.getPersonnage().estVivant()) {
            afficherMessage("Votre personnage est vaincu. Créez-en un nouveau.");
            return;
        }
        if (combatPanel == null || controleurCombat == null
                || personnageCombat != gameState.getPersonnage()
                || controleurCombat.getCombat().estTermine()) {
            creerCombat();
        }
        cartes.show(conteneur, CARTE_COMBAT);
    }

    private void creerCombat() {
        if (combatPanel != null) {
            conteneur.remove(combatPanel);
        }
        controleurCombat = new ControleurCombat(
                gameState, hasardCombat, gameState.getDifficulteIA(), null);
        personnageCombat = gameState.getPersonnage();
        combatPanel = new CombatPanel(controleurCombat);
        combatPanel.setRetourListener(this);
        conteneur.add(combatPanel, CARTE_COMBAT);
        conteneur.revalidate();
        conteneur.repaint();
    }

    /**
     * Injecte la graine aléatoire avant la première création du combat.
     *
     * @param hasard générateur déterministe utilisé par les tests d'interface
     */
    public void setHasardCombat(Hasard hasard) {
        if (hasard == null) {
            throw new IllegalArgumentException("Le generateur aleatoire est obligatoire.");
        }
        if (combatPanel != null) {
            throw new IllegalStateException("Le combat a deja ete cree.");
        }
        this.hasardCombat = hasard;
    }

    /** @return écran de combat créé, ou {@code null} avant la première ouverture */
    public CombatPanel getCombatPanel() {
        return combatPanel;
    }

    /** @return contrôleur de combat créé, ou {@code null} avant la première ouverture */
    public ControleurCombat getControleurCombat() {
        return controleurCombat;
    }

    /** @return écran de création utilisé par les tests d'interface */
    public NouvellePartiePanel getNouvellePartiePanel() {
        return nouvellePartiePanel;
    }

    /** @return état partagé de l'application graphique */
    public GameState getGameState() {
        return gameState;
    }

    /** @return personnage créé via l'interface, ou {@code null} */
    public Personnage getPersonnageCree() {
        return gameState.getPersonnage();
    }

    /** @return écran des statistiques */
    public StatistiquesPanel getStatistiquesPanel() {
        return statistiquesPanel;
    }

    /** @return écran de l'historique */
    public HistoriquePanel getHistoriquePanel() {
        return historiquePanel;
    }

    /**
     * Vérifie qu'un personnage est prêt à combattre et l'annonce dans la barre
     * de statut. La navigation réelle est faite par {@link #afficherCombat()},
     * appelée dès la validation de la création.
     *
     * @return {@code true} si un personnage est disponible pour le combat
     */
    public boolean preparerNavigationCombat() {
        if (!gameState.aPersonnage()) {
            afficherMessage("Créez d'abord un personnage avant de combattre.");
            return false;
        }
        afficherMessage("Combat prêt : " + gameState.getPersonnage()
                + ". Écran de combat affiché.");
        return true;
    }

    /** @return panneau de menu utilisé par les tests d'interface */
    public MenuPanel getMenuPanel() {
        return menuPanel;
    }

    /** @return label de statut utilisé par les tests d'interface */
    public JLabel getStatut() {
        return statut;
    }

    @Override
    public void nouvellePartieDemandee() {
        afficherCreation();
        afficherMessage("Création d'un personnage : choisissez sa classe et son arme.");
    }

    @Override
    public void retourDemandee() {
        if (combatPanel != null && combatPanel.isShowing()) {
            combatPanel.terminerAnimation();
        }
        if (combatPanel != null) {
            conteneur.remove(combatPanel);
            combatPanel = null;
            controleurCombat = null;
            personnageCombat = null;
            conteneur.revalidate();
            conteneur.repaint();
        }
        afficherMenu();
        afficherMessage("Retour au menu principal.");
    }

    @Override
    public void creationValidee(Personnage personnage) {
        gameState.setPersonnage(personnage);
        nouvellePartiePanel.confirmerCreation();
        combatDemande();
    }

    /**
     * Lance le combat avec le personnage courant. Méthode publique afin que les
     * tests puissent vérifier la transition sans simuler tout le formulaire.
     */
    public void combatDemande() {
        if (!gameState.aPersonnage() || !gameState.getPersonnage().estVivant()) {
            afficherMessage("Créez un personnage vivant avant de combattre.");
            return;
        }
        afficherCombat();
        if (controleurCombat == null) {
            return;
        }
        afficherMessage("Combat lancé : " + gameState.getPersonnage().getNom()
                + " affronte " + controleurCombat.getAdversaire().getNom() + ".");
    }

    @Override
    public void statistiquesDemandees() {
        statistiquesPanel.actualiser(gameState);
        cartes.show(conteneur, CARTE_STATISTIQUES);
        afficherMessage("Statistiques du joueur.");
    }

    @Override
    public void historiqueDemandee() {
        historiquePanel.actualiser(gameState);
        cartes.show(conteneur, CARTE_HISTORIQUE);
        afficherMessage("Historique des combats de la session.");
    }

    @Override
    public void quitterDemandee() {
        // Déclenche le même traitement que la croix de la fenêtre.
        dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING));
    }

    @Override
    public void difficulteIAChangee(DifficulteIA difficulte) {
        gameState.setDifficulteIA(difficulte);
        afficherMessage("Difficulte IA : " + difficulte.getLibelle()
                + ". Elle sera appliquee au prochain combat.");
    }

    private void afficherMessage(String message) {
        statut.setText(message);
    }

    /** Point d'entrée de l'interface graphique. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new MainFrame().setVisible(true);
            }
        });
    }
}
