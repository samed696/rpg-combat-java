package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JViewport;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicListUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.BasicTableUI;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

/**
 * Styles communs de l'interface graphique : Dark Fantasy RPG.
 *
 * <p>Cette classe utilitaire ne contient aucune règle de jeu. Elle centralise
 * les couleurs, les polices, le chargement des images locales et la fabrication
 * des composants afin que tous les écrans aient la même identité visuelle.</p>
 *
 * <p>Les images sont lues depuis le classpath ({@code resources/images} est
 * déclaré comme dossier source dans Eclipse) avec un repli sur le dossier
 * {@code resources/images} du projet. Aucun accès réseau n'est effectué.</p>
 */
public final class Theme {

    /** Fond principal, presque noir. */
    public static final Color FOND = new Color(10, 10, 13);
    /** Fond des panneaux légèrement plus clair. */
    public static final Color PANNEAU = new Color(22, 22, 28);
    /** Fond des champs, listes et zones de texte. */
    public static final Color CHAMP = new Color(12, 12, 17);
    /** Or utilisé pour les titres et les bordures. */
    public static final Color OR = new Color(198, 160, 66);
    /** Or clair utilisé pour le texte des boutons. */
    public static final Color OR_CLAIR = new Color(246, 215, 125);
    /** Or sombre pour les ombres et les dégradés. */
    public static final Color OR_SOMBRE = new Color(120, 82, 26);
    /** Rouge foncé des boutons au repos. */
    public static final Color ROUGE_FONCE = new Color(92, 18, 26);
    /** Rouge plus vif au survol. */
    public static final Color ROUGE_SURVOL = new Color(132, 28, 38);
    /** Texte principal. */
    public static final Color TEXTE = new Color(238, 232, 220);
    /** Texte secondaire, moins visible. */
    public static final Color TEXTE_ATTENUE = new Color(156, 150, 140);

    public static final Font TITRE = new Font(Font.SERIF, Font.BOLD, 36);
    public static final Font TITRE_FANTASY = creerPoliceFantasy(40);
    public static final Font SOUS_TITRE = new Font(Font.SERIF, Font.ITALIC, 16);
    public static final Font BOUTON = new Font(Font.SANS_SERIF, Font.BOLD, 17);
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font PETIT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    private static final Dimension TAILLE_BOUTON = new Dimension(280, 52);
    private static final Dimension TAILLE_BOUTON_ICONE = new Dimension(322, 60);

    static {
        // Même si un écran est construit avant MainFrame, les valeurs par défaut
        // sombres sont déjà en place dans le LookAndFeel courant.
        installerStyleSwing();
    }

    private Theme() {
        throw new AssertionError("Classe de style : instanciation interdite.");
    }

    /**
     * Chargement d'une image locale sans dépendance réseau.
     *
     * @param nomFichier nom simple du fichier dans {@code resources/images}
     * @return image chargée, ou {@code null} si le fichier est absent
     */
    public static BufferedImage chargerImage(String nomFichier) {
        String chemin = "images/" + nomFichier;
        InputStream entree = Theme.class.getClassLoader().getResourceAsStream(chemin);
        try {
            if (entree != null) {
                return ImageIO.read(entree);
            }
            File fichier = new File("resources/images/" + nomFichier);
            if (fichier.isFile()) {
                return ImageIO.read(fichier);
            }
            return null;
        } catch (IOException e) {
            return null;
        } finally {
            if (entree != null) {
                try {
                    entree.close();
                } catch (IOException e) {
                    // Fermeture silencieuse : l'image est déjà lue.
                }
            }
        }
    }

    /** @return icône locale, ou {@code null} si le fichier est absent */
    public static ImageIcon chargerIcone(String nomFichier) {
        BufferedImage image = chargerImage(nomFichier);
        return (image == null) ? null : new ImageIcon(image);
    }

    /**
     * Portrait local associé au nom métier d'une classe.
     *
     * @param classe valeur renvoyée par {@code Personnage.getClasse()}
     * @return nom de fichier dans {@code resources/images}
     */
    public static String imageClasse(String classe) {
        if ("Guerrier".equals(classe)) {
            return "classe_guerrier.png";
        }
        if ("Mage".equals(classe)) {
            return "classe_mage.png";
        }
        if ("Archer".equals(classe)) {
            return "classe_archer.png";
        }
        if ("Paladin".equals(classe)) {
            return "classe_paladin.png";
        }
        return "classe_guerrier.png";
    }

    /**
     * Sprite Fantasy HD associé à la classe d'un combattant.
     *
     * @param classe valeur renvoyée par {@code Personnage.getClasse()}
     * @return chemin du PNG dans {@code resources/images/characters}
     */
    public static String imagePersonnage(String classe) {
        if ("Mage".equals(classe)) {
            return "characters/mage.png";
        }
        if ("Archer".equals(classe)) {
            return "characters/archer.png";
        }
        if ("Paladin".equals(classe)) {
            return "characters/paladin.png";
        }
        return "characters/warrior.png";
    }

    /** @return sprite générique de l'adversaire */
    public static String imageAdversaire() {
        return "characters/enemy.png";
    }

    /**
     * Crée un bouton personnalisé avec bordure dorée et effet au survol.
     *
     * @param texte libellé affiché
     * @return bouton prêt à être ajouté à un panneau
     */
    public static JButton creerBouton(String texte) {
        final JButton bouton = new JButton(texte);
        appliquerStyleBouton(bouton, TAILLE_BOUTON);
        return bouton;
    }

    /**
     * Crée un bouton de menu avec icône locale, bordure dorée et survol animé.
     *
     * @param texte libellé affiché
     * @param icone nom du fichier PNG dans {@code resources/images}
     * @return bouton prêt à être ajouté au menu
     */
    public static JButton creerBoutonAvecIcone(String texte, String icone) {
        ImageIcon illustration = chargerIcone(icone);
        JButton bouton = (illustration == null) ? new JButton(texte) : new JButton(texte, illustration);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setHorizontalTextPosition(SwingConstants.RIGHT);
        bouton.setVerticalTextPosition(SwingConstants.CENTER);
        bouton.setIconTextGap(16);
        appliquerStyleBouton(bouton, TAILLE_BOUTON_ICONE);
        return bouton;
    }

    private static void appliquerStyleBouton(final JButton bouton, Dimension taille) {
        // Le delegate Basic garantit nos couleurs, même si le LookAndFeel
        // système dessine sinon des boutons clairs.
        bouton.setUI(new BasicButtonUI());
        bouton.setFont(BOUTON);
        bouton.setForeground(OR_CLAIR);
        bouton.setBackground(ROUGE_FONCE);
        bouton.setOpaque(true);
        bouton.setContentAreaFilled(true);
        bouton.setFocusPainted(false);
        bouton.setBorderPainted(true);
        bouton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OR, 2),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        bouton.setPreferredSize(taille);
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bouton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent evenement) {
                bouton.setBackground(ROUGE_SURVOL);
                bouton.setForeground(Color.WHITE);
                bouton.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(OR_CLAIR, 3),
                        BorderFactory.createEmptyBorder(9, 17, 9, 17)));
            }

            @Override
            public void mouseExited(MouseEvent evenement) {
                bouton.setBackground(ROUGE_FONCE);
                bouton.setForeground(OR_CLAIR);
                bouton.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(OR, 2),
                        BorderFactory.createEmptyBorder(10, 18, 10, 18)));
            }

            @Override
            public void mousePressed(MouseEvent evenement) {
                bouton.setBackground(new Color(60, 10, 16));
            }

            @Override
            public void mouseReleased(MouseEvent evenement) {
                bouton.setBackground(ROUGE_SURVOL);
            }
        });
    }

    /** @return titre principal doré, centré */
    public static JLabel creerTitre(String texte) {
        JLabel titre = new JLabel(texte, SwingConstants.CENTER);
        titre.setFont(TITRE);
        titre.setForeground(OR);
        return titre;
    }

    /** @return sous-titre italique discret */
    public static JLabel creerSousTitre(String texte) {
        JLabel sousTitre = new JLabel(texte, SwingConstants.CENTER);
        sousTitre.setFont(SOUS_TITRE);
        sousTitre.setForeground(OR_CLAIR);
        return sousTitre;
    }

    /** @return ligne de séparation dorée */
    public static JSeparator creerSeparateur() {
        JSeparator separateur = new JSeparator(SwingConstants.HORIZONTAL);
        separateur.setForeground(OR);
        separateur.setBackground(OR);
        return separateur;
    }

    /** @return séparateur orné chargé depuis {@code resources/images} */
    public static JLabel creerSeparateurOrne() {
        JLabel separateur = new JLabel(chargerIcone("menu_divider.png"));
        separateur.setHorizontalAlignment(SwingConstants.CENTER);
        separateur.setOpaque(false);
        return separateur;
    }

    /** @return label de statut en bas de fenêtre */
    public static JLabel creerStatut(String texte) {
        JLabel statut = new JLabel(texte);
        statut.setFont(PETIT);
        statut.setForeground(OR_CLAIR);
        statut.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        return statut;
    }

    /** @return bordure double or utilisée pour les cadres */
    public static javax.swing.border.Border creerCadreDore() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OR_SOMBRE, 2),
                BorderFactory.createLineBorder(OR, 1));
    }

    /** @return pinceau fin doré pour les ornements dessinés */
    public static BasicStroke traitDore() {
        return new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /** @return dégradé doré vertical entre deux hauteurs */
    public static GradientPaint degradeOr(int debut, int fin) {
        return new GradientPaint(0, debut, OR_CLAIR, 0, fin, OR_SOMBRE);
    }

    // ------------------------------------------------------------------
    // Styles réutilisables des composants Swing (anti-apparence blanche)
    // ------------------------------------------------------------------

    /**
     * Applique les valeurs par défaut sombres du LookAndFeel courant.
     *
     * <p>Changer seulement {@code setBackground} ne suffit pas : certains
     * delegates Windows continuent à peindre leurs composants en blanc. Cette
     * méthode force les couleurs UIManager avant la construction des écrans.</p>
     */
    public static void installerStyleSwing() {
        UIManager.put("Panel.background", FOND);
        UIManager.put("Panel.foreground", TEXTE);
        UIManager.put("Label.foreground", TEXTE);
        UIManager.put("TextField.background", CHAMP);
        UIManager.put("TextField.foreground", TEXTE);
        UIManager.put("TextField.caretForeground", OR_CLAIR);
        UIManager.put("TextField.selectionBackground", ROUGE_FONCE);
        UIManager.put("TextField.selectionForeground", OR_CLAIR);
        UIManager.put("TextArea.background", CHAMP);
        UIManager.put("TextArea.foreground", TEXTE);
        UIManager.put("TextArea.caretForeground", OR_CLAIR);
        UIManager.put("TextArea.selectionBackground", ROUGE_FONCE);
        UIManager.put("TextArea.selectionForeground", OR_CLAIR);
        UIManager.put("FormattedTextField.background", CHAMP);
        UIManager.put("FormattedTextField.foreground", TEXTE);
        UIManager.put("FormattedTextField.caretForeground", OR_CLAIR);
        UIManager.put("FormattedTextField.selectionBackground", ROUGE_FONCE);
        UIManager.put("FormattedTextField.selectionForeground", OR_CLAIR);
        UIManager.put("PasswordField.background", CHAMP);
        UIManager.put("PasswordField.foreground", TEXTE);
        UIManager.put("ComboBox.background", CHAMP);
        UIManager.put("ComboBox.foreground", TEXTE);
        UIManager.put("ComboBox.selectionBackground", ROUGE_FONCE);
        UIManager.put("ComboBox.selectionForeground", OR_CLAIR);
        UIManager.put("ComboBox.buttonBackground", ROUGE_FONCE);
        UIManager.put("ComboBox.buttonDarkShadow", OR_SOMBRE);
        UIManager.put("ComboBox.buttonHighlight", OR_CLAIR);
        UIManager.put("ComboBox.buttonShadow", OR_SOMBRE);
        UIManager.put("List.background", CHAMP);
        UIManager.put("List.foreground", TEXTE);
        UIManager.put("List.selectionBackground", ROUGE_FONCE);
        UIManager.put("List.selectionForeground", OR_CLAIR);
        UIManager.put("Table.background", CHAMP);
        UIManager.put("Table.foreground", TEXTE);
        UIManager.put("Table.selectionBackground", ROUGE_FONCE);
        UIManager.put("Table.selectionForeground", OR_CLAIR);
        UIManager.put("Table.gridColor", OR_SOMBRE);
        UIManager.put("TableHeader.background", PANNEAU);
        UIManager.put("TableHeader.foreground", OR);
        UIManager.put("ScrollPane.background", PANNEAU);
        UIManager.put("Viewport.background", CHAMP);
        UIManager.put("Spinner.background", CHAMP);
        UIManager.put("Spinner.foreground", TEXTE);
        UIManager.put("OptionPane.background", FOND);
        UIManager.put("OptionPane.foreground", TEXTE);
        UIManager.put("OptionPane.messageForeground", TEXTE);
        UIManager.put("OptionPane.buttonBackground", ROUGE_FONCE);
        UIManager.put("OptionPane.buttonForeground", OR_CLAIR);
        UIManager.put("OptionPane.buttonBorderColor", OR);
        UIManager.put("TitledBorder.titleColor", OR);
    }

    /** @return bordure normale d'un champ, dorée et discrète */
    private static javax.swing.border.Border bordureChamp() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OR, 1),
                BorderFactory.createEmptyBorder(5, 9, 5, 9));
    }

    /** @return bordure d'un champ quand il a le focus */
    private static javax.swing.border.Border bordureChampFocus() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OR_CLAIR, 2),
                BorderFactory.createEmptyBorder(4, 8, 4, 8));
    }

    /** Applique le thème sombre à un {@link JTextField}. */
    public static void styliserChamp(final JTextField champ) {
        champ.setUI(new javax.swing.plaf.basic.BasicTextFieldUI());
        champ.setFont(NORMAL);
        champ.setBackground(CHAMP);
        champ.setForeground(TEXTE);
        champ.setCaretColor(OR_CLAIR);
        champ.setSelectionColor(ROUGE_FONCE);
        champ.setSelectedTextColor(OR_CLAIR);
        champ.setOpaque(true);
        champ.setBorder(bordureChamp());
        if (!Boolean.TRUE.equals(champ.getClientProperty("theme.focus"))) {
            champ.putClientProperty("theme.focus", Boolean.TRUE);
            champ.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent evenement) {
                    champ.setBorder(bordureChampFocus());
                }

                @Override
                public void focusLost(FocusEvent evenement) {
                    champ.setBorder(bordureChamp());
                }
            });
        }
    }

    /** Applique le thème sombre à un {@link JFormattedTextField}. */
    public static void styliserChampFormate(JFormattedTextField champ) {
        styliserChamp(champ);
    }

    /** Applique le thème sombre à une {@link JTextArea} non éditable ou non. */
    public static void styliserZoneTexte(JTextArea zone) {
        zone.setUI(new BasicTextAreaUI());
        zone.setFont(PETIT);
        zone.setBackground(CHAMP);
        zone.setForeground(TEXTE);
        zone.setCaretColor(OR_CLAIR);
        zone.setSelectionColor(ROUGE_FONCE);
        zone.setSelectedTextColor(OR_CLAIR);
        zone.setOpaque(true);
        zone.setBorder(BorderFactory.createLineBorder(OR_SOMBRE, 1));
    }

    /**
     * Stylise une liste déroulante sans changer son modèle : les valeurs métier
     * restent exactement celles fournies par l'appelant.
     */
    public static void styliserComboBox(JComboBox<?> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                return new FlecheTheme(SwingConstants.SOUTH, 15);
            }
        });
        combo.setFont(NORMAL);
        combo.setBackground(CHAMP);
        combo.setForeground(TEXTE);
        combo.setOpaque(true);
        combo.setBorder(BorderFactory.createLineBorder(OR, 1));
        combo.setRenderer(new CelluleSombre());
    }

    /** Stylise un {@link JSpinner}, y compris ses flèches de navigation. */
    public static void styliserSpinner(final JSpinner spinner) {
        spinner.setUI(new BasicSpinnerUI() {
            @Override
            protected Component createNextButton() {
                JButton bouton = new FlecheTheme(SwingConstants.NORTH, 13);
                bouton.addActionListener(new java.awt.event.ActionListener() {
                    @Override
                    public void actionPerformed(java.awt.event.ActionEvent evenement) {
                        Object valeur = spinner.getNextValue();
                        if (valeur != null) {
                            spinner.setValue(valeur);
                        }
                    }
                });
                bouton.setName("Spinner.nextButton");
                return bouton;
            }

            @Override
            protected Component createPreviousButton() {
                JButton bouton = new FlecheTheme(SwingConstants.SOUTH, 13);
                bouton.addActionListener(new java.awt.event.ActionListener() {
                    @Override
                    public void actionPerformed(java.awt.event.ActionEvent evenement) {
                        Object valeur = spinner.getPreviousValue();
                        if (valeur != null) {
                            spinner.setValue(valeur);
                        }
                    }
                });
                bouton.setName("Spinner.previousButton");
                return bouton;
            }
        });
        spinner.setFont(NORMAL);
        spinner.setBackground(CHAMP);
        spinner.setForeground(TEXTE);
        spinner.setBorder(BorderFactory.createLineBorder(OR, 1));
        stylerEditeurSpinner(spinner.getEditor());
    }

    private static void stylerEditeurSpinner(Component editeur) {
        if (editeur instanceof JTextField) {
            styliserChamp((JTextField) editeur);
        } else if (editeur instanceof Container) {
            Component[] enfants = ((Container) editeur).getComponents();
            for (int i = 0; i < enfants.length; i++) {
                stylerEditeurSpinner(enfants[i]);
            }
        }
    }

    /** Stylise un {@link JScrollPane} et ses deux barres de défilement. */
    public static void styliserDefilement(JScrollPane pane) {
        pane.setUI(new BasicScrollPaneUI());
        pane.setBackground(PANNEAU);
        pane.setForeground(TEXTE);
        pane.setBorder(BorderFactory.createLineBorder(OR_SOMBRE, 1));
        JViewport viewport = pane.getViewport();
        if (viewport != null) {
            viewport.setBackground(CHAMP);
        }
        styliserBarreDefilement(pane.getVerticalScrollBar());
        styliserBarreDefilement(pane.getHorizontalScrollBar());
    }

    private static void styliserBarreDefilement(JScrollBar barre) {
        if (barre == null) {
            return;
        }
        barre.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = ROUGE_FONCE;
                trackColor = CHAMP;
                thumbHighlightColor = OR_SOMBRE;
                thumbDarkShadowColor = OR_SOMBRE;
                thumbLightShadowColor = OR_SOMBRE;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return new FlecheTheme(orientation, 13);
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return new FlecheTheme(orientation, 13);
            }
        });
        barre.setBackground(CHAMP);
        barre.setForeground(OR_CLAIR);
        barre.setPreferredSize(new Dimension(13, 40));
    }

    /** Stylise une {@link JList}, y compris sa sélection et sa cellule. */
    public static void styliserListe(JList<?> liste) {
        liste.setUI(new BasicListUI());
        liste.setFont(NORMAL);
        liste.setBackground(CHAMP);
        liste.setForeground(TEXTE);
        liste.setSelectionBackground(ROUGE_FONCE);
        liste.setSelectionForeground(OR_CLAIR);
        liste.setBorder(BorderFactory.createLineBorder(OR_SOMBRE, 1));
        liste.setCellRenderer(new CelluleSombre());
    }

    /** Stylise un {@link JTable} et son en-tête dans le même thème. */
    public static void styliserTableau(JTable table) {
        table.setUI(new BasicTableUI());
        table.setFont(PETIT);
        table.setBackground(CHAMP);
        table.setForeground(TEXTE);
        table.setSelectionBackground(ROUGE_FONCE);
        table.setSelectionForeground(OR_CLAIR);
        table.setGridColor(OR_SOMBRE);
        table.setRowHeight(24);
        table.getTableHeader().setBackground(PANNEAU);
        table.getTableHeader().setForeground(OR);
    }

    /** Applique le fond sombre à un {@link JOptionPane} et à ses panneaux. */
    public static void styliserOptionPane(JOptionPane pane) {
        pane.setBackground(FOND);
        pane.setForeground(TEXTE);
        appliquerFondSombre(pane);
    }

    private static void appliquerFondSombre(Component composant) {
        if (composant instanceof JPanel) {
            ((JPanel) composant).setBackground(FOND);
        }
        if (composant instanceof Container) {
            Component[] enfants = ((Container) composant).getComponents();
            for (int i = 0; i < enfants.length; i++) {
                appliquerFondSombre(enfants[i]);
            }
        }
    }

    /** Stylise un bouton de classe avec un état sélectionné clairement doré. */
    public static void styliserBoutonClasse(final JToggleButton bouton) {
        bouton.setUI(new BasicToggleButtonUI());
        bouton.setFont(PETIT);
        bouton.setFocusPainted(false);
        bouton.setOpaque(true);
        bouton.setContentAreaFilled(true);
        bouton.setHorizontalTextPosition(SwingConstants.CENTER);
        bouton.setVerticalTextPosition(SwingConstants.BOTTOM);
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        appliquerEtatClasse(bouton);
        bouton.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent evenement) {
                appliquerEtatClasse(bouton);
            }
        });
    }

    private static void appliquerEtatClasse(JToggleButton bouton) {
        if (bouton.isSelected()) {
            bouton.setBackground(ROUGE_SURVOL);
            bouton.setForeground(OR_CLAIR);
            bouton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(OR_CLAIR, 3),
                    BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        } else {
            bouton.setBackground(ROUGE_FONCE);
            bouton.setForeground(TEXTE);
            bouton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(OR_SOMBRE, 2),
                    BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        }
    }

    /** Cellule sombre partagée par les combos, listes et tables légères. */
    private static final class CelluleSombre extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> liste, Object valeur,
                                                      int index, boolean selectionne,
                                                      boolean aLeFocus) {
            super.getListCellRendererComponent(liste, valeur, index, selectionne, aLeFocus);
            setFont(NORMAL);
            setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
            if (selectionne) {
                setBackground(ROUGE_FONCE);
                setForeground(OR_CLAIR);
            } else {
                setBackground(CHAMP);
                setForeground(TEXTE);
            }
            return this;
        }
    }

    /** Flèche dessinée à la main, sans dépendance au LookAndFeel système. */
    private static final class FlecheTheme extends JButton {

        private static final long serialVersionUID = 1L;
        private final int direction;

        FlecheTheme(int direction, int taille) {
            this.direction = direction;
            setUI(new BasicButtonUI());
            setFocusable(false);
            setOpaque(true);
            setBackground(ROUGE_FONCE);
            setForeground(OR_CLAIR);
            setBorder(BorderFactory.createLineBorder(OR_SOMBRE, 1));
            setPreferredSize(new Dimension(taille, taille));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(OR_CLAIR);
            GeneralPath fleche = new GeneralPath();
            int x = getWidth() / 2;
            int y = getHeight() / 2;
            int r = Math.max(3, Math.min(getWidth(), getHeight()) / 5);
            if (direction == SwingConstants.NORTH) {
                fleche.moveTo(x, y - r);
                fleche.lineTo(x + r, y + r / 2);
                fleche.lineTo(x - r, y + r / 2);
            } else if (direction == SwingConstants.WEST) {
                fleche.moveTo(x - r, y);
                fleche.lineTo(x + r / 2, y + r);
                fleche.lineTo(x + r / 2, y - r);
            } else if (direction == SwingConstants.EAST) {
                fleche.moveTo(x + r, y);
                fleche.lineTo(x - r / 2, y + r);
                fleche.lineTo(x - r / 2, y - r);
            } else {
                fleche.moveTo(x, y + r);
                fleche.lineTo(x + r, y - r / 2);
                fleche.lineTo(x - r, y - r / 2);
            }
            fleche.closePath();
            g.fill(fleche);
            g.dispose();
        }
    }

    private static Font creerPoliceFantasy(int taille) {
        String[] candidates = {"Georgia", "Palatino Linotype", "Book Antiqua", "Times New Roman"};
        String[] disponibles = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        for (int i = 0; i < candidates.length; i++) {
            for (int j = 0; j < disponibles.length; j++) {
                if (candidates[i].equalsIgnoreCase(disponibles[j])) {
                    return new Font(candidates[i], Font.BOLD, taille);
                }
            }
        }
        return new Font(Font.SERIF, Font.BOLD, taille);
    }
}
