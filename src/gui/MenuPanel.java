package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import model.DifficulteIA;

/**
 * Écran d'accueil Dark Fantasy de l'interface graphique.
 *
 * <p><strong>Vue (MVC) :</strong> ce panneau ne connaît aucune règle métier ;
 * seule l'énumération {@link DifficulteIA} est affichée pour le choix de l'IA.
 * Il prévient un {@link MenuListener} quand l'utilisateur clique sur un bouton
 * ou change la difficulté. Le contrôleur est branché sans modifier ce panneau.</p>
 *
 * <p><strong>Mise en page :</strong> trois zones indépendantes et imbriquées,
 * sans position absolue :</p>
 * <ul>
 *   <li>{@code NORTH} : en-tête avec titre adaptatif, sous-titre et séparateur ;</li>
 *   <li>{@code CENTER} : zone de menu avec les quatre boutons et le choix de difficulté ;</li>
 *   <li>{@code SOUTH} : pied de page réservé, donc jamais superposé aux boutons.</li>
 * </ul>
 * <p>Chaque zone utilise {@link BorderLayout} ou {@link GridBagLayout} avec des
 * poids non nuls : les composants se redimensionnent avec la fenêtre.</p>
 */
public class MenuPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /**
     * Contrat entre la vue du menu et le contrôleur de l'application.
     * L'implémentation actuelle se trouve dans {@code MainFrame} et ouvre
     * directement les écrans correspondants.
     */
    public interface MenuListener {
        void nouvellePartieDemandee();

        void statistiquesDemandees();

        void historiqueDemandee();

        void quitterDemandee();

        void difficulteIAChangee(DifficulteIA difficulte);
    }

    private MenuListener listener;

    private final BufferedImage fond;
    private final JComboBox<DifficulteIA> difficulteIA;
    private final JLabel descriptionDifficulte;

    /** Construit l'écran d'accueil et ses boutons. */
    public MenuPanel() {
        super(new BorderLayout(0, 0));
        setOpaque(true);
        setBackground(Theme.FOND);
        fond = Theme.chargerImage("menu_background.png");

        descriptionDifficulte = Theme.creerSousTitre("");
        descriptionDifficulte.setFont(Theme.PETIT);
        difficulteIA = new JComboBox<DifficulteIA>(DifficulteIA.values());
        difficulteIA.setSelectedItem(DifficulteIA.NORMAL);
        difficulteIA.setToolTipText("Difficulte de l'adversaire controle par l'IA");
        Theme.styliserComboBox(difficulteIA);
        difficulteIA.setPreferredSize(new Dimension(320, 36));
        difficulteIA.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                DifficulteIA choix = (DifficulteIA) difficulteIA.getSelectedItem();
                descriptionDifficulte.setText(decrireDifficulte(choix));
                if (listener != null) {
                    listener.difficulteIAChangee(choix);
                }
            }
        });
        descriptionDifficulte.setText(
                decrireDifficulte((DifficulteIA) difficulteIA.getSelectedItem()));

        add(new HeaderPanel(), BorderLayout.NORTH);
        add(new ZoneMenu(), BorderLayout.CENTER);
        add(new FooterPanel(), BorderLayout.SOUTH);
    }

    /**
     * Branche le contrôleur qui recevra les demandes de l'utilisateur.
     *
     * @param listener contrôleur, ou {@code null} pour retirer le branchement
     */
    public void setMenuListener(MenuListener listener) {
        this.listener = listener;
    }

    /** @return difficulté actuellement sélectionnée dans le menu */
    public DifficulteIA getDifficulteIA() {
        return (DifficulteIA) difficulteIA.getSelectedItem();
    }

    /** @return présentation élégante et stable de la difficulté choisie */
    private static String decrireDifficulte(DifficulteIA difficulte) {
        if (difficulte == DifficulteIA.FACILE) {
            return "FACILE : difficulté accessible.";
        }
        if (difficulte == DifficulteIA.DIFFICILE) {
            return "DIFFICILE : adversaire stratégique.";
        }
        return "NORMAL : difficulté équilibrée.";
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (fond != null && getWidth() > 0 && getHeight() > 0) {
            double echelle = Math.max((double) getWidth() / fond.getWidth(),
                    (double) getHeight() / fond.getHeight());
            int largeur = (int) Math.ceil(fond.getWidth() * echelle);
            int hauteur = (int) Math.ceil(fond.getHeight() * echelle);
            int x = (getWidth() - largeur) / 2;
            int y = (getHeight() - hauteur) / 2;
            g.drawImage(fond, x, y, largeur, hauteur, this);
        }

        g.setPaint(new GradientPaint(0, 0, new Color(5, 5, 10, 140),
                0, getHeight(), new Color(3, 3, 7, 220)));
        g.fillRect(0, 0, getWidth(), getHeight());

        g.setStroke(Theme.traitDore());
        g.setColor(new Color(Theme.OR.getRed(), Theme.OR.getGreen(), Theme.OR.getBlue(), 150));
        g.drawRect(14, 14, getWidth() - 29, getHeight() - 29);
        g.setColor(new Color(Theme.OR_SOMBRE.getRed(), Theme.OR_SOMBRE.getGreen(),
                Theme.OR_SOMBRE.getBlue(), 140));
        g.drawRect(21, 21, getWidth() - 43, getHeight() - 43);
        dessinerOrnements(g);
        g.dispose();
    }

    private void dessinerOrnements(Graphics2D g) {
        int[] abscisses = {21, getWidth() - 21};
        int[] ordonnees = {21, getHeight() - 21};
        for (int i = 0; i < abscisses.length; i++) {
            for (int j = 0; j < ordonnees.length; j++) {
                int x = abscisses[i];
                int y = ordonnees[j];
                g.setColor(Theme.OR_CLAIR);
                g.drawLine(x - 12, y, x + 12, y);
                g.drawLine(x, y - 12, x, y + 12);
                losange(g, x, y, 4);
            }
        }
    }

    private static void losange(Graphics2D g, int x, int y, int rayon) {
        java.awt.geom.GeneralPath forme = new java.awt.geom.GeneralPath();
        forme.moveTo(x, y - rayon);
        forme.lineTo(x + rayon, y);
        forme.lineTo(x, y + rayon);
        forme.lineTo(x - rayon, y);
        forme.closePath();
        g.fill(forme);
    }

    // ------------------------------------------------------------------
    // Zone 1 : en-tête
    // ------------------------------------------------------------------

    /** En-tête : titre centré, sous-titre et séparateur, dans des lignes dédiées. */
    private static class HeaderPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        HeaderPanel() {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(24, 40, 6, 40));

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.anchor = GridBagConstraints.CENTER;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1.0;
            c.weighty = 0.0;

            c.gridy = 0;
            c.insets = new Insets(0, 0, 6, 0);
            add(new TitreFantasy("JEU DE COMBAT RPG"), c);

            c.gridy = 1;
            c.insets = new Insets(0, 0, 12, 0);
            add(Theme.creerSousTitre("Choisissez votre destin"), c);

            c.gridy = 2;
            c.insets = new Insets(0, 0, 0, 0);
            add(Theme.creerSeparateurOrne(), c);
        }
    }

    /**
     * Titre dont la police est réduite automatiquement si la largeur disponible
     * est insuffisante : le texte n'est jamais coupé, même après redimensionnement.
     */
    private static class TitreFantasy extends JLabel {

        private static final long serialVersionUID = 1L;
        private static final int ESPACEMENT = 4;
        private static final int MARGE = 16;

        TitreFantasy(String texte) {
            super(texte, SwingConstants.CENTER);
            setFont(Theme.TITRE_FANTASY);
            setForeground(Theme.OR);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Font police = policeAdaptee(getWidth() - 2 * MARGE);
            FontMetrics metriques = g.getFontMetrics(police);
            String texte = getText();
            int x = (getWidth() - largeur(metriques, texte)) / 2;
            int y = (getHeight() - metriques.getHeight()) / 2 + metriques.getAscent();

            g.setColor(new Color(0, 0, 0, 220));
            dessiner(g, metriques, police, texte, x + 3, y + 3);
            g.setPaint(Theme.degradeOr(y - metriques.getAscent(), y + metriques.getDescent() + 4));
            dessiner(g, metriques, police, texte, x, y);
            g.setColor(new Color(255, 242, 196, 75));
            dessiner(g, metriques, police, texte, x, y - 1);
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics metriques = getFontMetrics(Theme.TITRE_FANTASY);
            return new Dimension(largeur(metriques, getText()) + 2 * MARGE,
                    metriques.getHeight() + 18);
        }

        @Override
        public Dimension getMinimumSize() {
            // Autorise GridBagLayout à réduire le titre si la fenêtre devient étroite.
            return new Dimension(80, 30);
        }

        private Font policeAdaptee(int largeurDisponible) {
            FontMetrics metriques = getFontMetrics(Theme.TITRE_FANTASY);
            int naturelle = largeur(metriques, getText());
            if (largeurDisponible <= 0 || naturelle <= largeurDisponible) {
                return Theme.TITRE_FANTASY;
            }
            float echelle = (float) largeurDisponible / naturelle;
            float taille = Math.max(14f, Theme.TITRE_FANTASY.getSize2D() * echelle);
            return Theme.TITRE_FANTASY.deriveFont(Font.BOLD, taille);
        }

        private static int largeur(FontMetrics metriques, String texte) {
            int total = 0;
            for (int i = 0; i < texte.length(); i++) {
                total += metriques.charWidth(texte.charAt(i)) + ESPACEMENT;
            }
            return Math.max(0, total - ESPACEMENT);
        }

        private static void dessiner(Graphics2D g, FontMetrics metriques, Font police,
                                     String texte, int x, int y) {
            g.setFont(police);
            int position = x;
            for (int i = 0; i < texte.length(); i++) {
                char lettre = texte.charAt(i);
                g.drawString(String.valueOf(lettre), position, y);
                position += metriques.charWidth(lettre) + ESPACEMENT;
            }
        }
    }

    // ------------------------------------------------------------------
    // Zone 2 : menu
    // ------------------------------------------------------------------

    /**
     * Zone centrale : un seul cadre, centré par GridBagLayout avec des poids
     * égaux à 1, donc toujours contenu dans l'espace disponible.
     */
    private class ZoneMenu extends JPanel {

        private static final long serialVersionUID = 1L;

        ZoneMenu() {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 40, 6, 40));

            JScrollPane defilement = new JScrollPane(creerPanneauBoutons(),
                    JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            Theme.styliserDefilement(defilement);
            defilement.setBorder(null);
            defilement.getViewport().setBorder(null);
            defilement.getViewport().setOpaque(false);
            defilement.getViewport().setBackground(Theme.FOND);

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = 0;
            c.anchor = GridBagConstraints.CENTER;
            c.fill = GridBagConstraints.BOTH;
            c.weightx = 1.0;
            c.weighty = 1.0;
            add(defilement, c);
        }
    }

    /** Construit le cadre, les quatre boutons et le sélecteur de difficulté de l'IA. */
    private JPanel creerPanneauBoutons() {
        PanneauBoutons cadre = new PanneauBoutons();

        JButton nouvellePartie = Theme.creerBoutonAvecIcone(
                "Nouvelle partie", "menu_icon_new.png");
        JButton statistiques = Theme.creerBoutonAvecIcone(
                "Statistiques", "menu_icon_stats.png");
        JButton historique = Theme.creerBoutonAvecIcone(
                "Historique", "menu_icon_history.png");
        JButton quitter = Theme.creerBoutonAvecIcone(
                "Quitter", "menu_icon_exit.png");

        // « Nouvelle partie » reste l'unique action de lancement de partie.
        nouvellePartie.setFont(Theme.BOUTON.deriveFont(Font.BOLD, 19f));
        nouvellePartie.setPreferredSize(new Dimension(360, 60));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 1.0;
        c.weighty = 0.0;
        c.insets = new Insets(0, 0, 14, 0);
        c.gridy = 0;
        cadre.add(nouvellePartie, c);
        c.insets = new Insets(0, 0, 6, 0);
        c.gridy = 1;
        cadre.add(statistiques, c);
        c.gridy = 2;
        cadre.add(historique, c);
        c.insets = new Insets(14, 0, 0, 0);
        c.gridy = 3;
        cadre.add(quitter, c);

        JLabel libelleDifficulte = new JLabel("DIFFICULTÉ DE L'IA", SwingConstants.CENTER);
        libelleDifficulte.setFont(Theme.PETIT);
        libelleDifficulte.setForeground(Theme.OR_CLAIR);
        c.gridy = 4;
        c.insets = new Insets(18, 0, 2, 0);
        cadre.add(libelleDifficulte, c);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 0, 0);
        cadre.add(difficulteIA, c);
        c.gridy = 6;
        c.insets = new Insets(6, 0, 0, 0);
        cadre.add(descriptionDifficulte, c);

        nouvellePartie.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (listener != null) {
                    listener.nouvellePartieDemandee();
                }
            }
        });
        statistiques.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (listener != null) {
                    listener.statistiquesDemandees();
                }
            }
        });
        historique.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (listener != null) {
                    listener.historiqueDemandee();
                }
            }
        });
        quitter.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (listener != null) {
                    listener.quitterDemandee();
                }
            }
        });
        return cadre;
    }

    /** Cadre translucent avec double liseré doré et ornements d'angle. */
    private static class PanneauBoutons extends JPanel {

        private static final long serialVersionUID = 1L;

        PanneauBoutons() {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 30, 12, 30));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int largeur = getWidth() - 5;
            int hauteur = getHeight() - 5;
            g.setColor(new Color(6, 6, 11, 205));
            g.fillRoundRect(2, 2, largeur, hauteur, 18, 18);
            g.setStroke(new BasicStroke(2f));
            g.setColor(Theme.OR);
            g.drawRoundRect(2, 2, largeur, hauteur, 18, 18);
            g.setColor(Theme.OR_SOMBRE);
            g.drawRoundRect(9, 9, largeur - 14, hauteur - 14, 14, 14);
            g.setColor(Theme.OR_CLAIR);
            g.fillOval(2, getHeight() / 2 - 3, 6, 6);
            g.fillOval(getWidth() - 8, getHeight() / 2 - 3, 6, 6);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Zone 3 : pied de page
    // ------------------------------------------------------------------

    /** Pied de page réservé : il ne peut plus chevaucher les boutons. */
    private static class FooterPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        FooterPanel() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 40, 14, 40));
            JLabel mention = new JLabel("JAVA 8  •  SWING  •  ARCHITECTURE MVC",
                    SwingConstants.CENTER);
            mention.setFont(Theme.PETIT);
            mention.setForeground(new Color(210, 180, 108));
            add(mention, BorderLayout.CENTER);
        }
    }
}
