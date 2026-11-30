package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import model.Joueur;

/** Écran Swing des statistiques du joueur de la session. */
public class StatistiquesPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Contrat de navigation entre cet écran et le contrôleur principal. */
    public interface RetourListener {
        void retourDemandee();
    }

    private final JLabel combats;
    private final JLabel victoires;
    private final JLabel defaites;
    private final JLabel taux;
    private RetourListener listener;

    /** Construit l'écran à partir d'un {@link GameState} déjà existant. */
    public StatistiquesPanel(GameState gameState) {
        super(new BorderLayout(0, 0));
        if (gameState == null) {
            throw new IllegalArgumentException("L'etat de jeu est obligatoire.");
        }
        setOpaque(true);
        setBackground(Theme.FOND);

        JPanel titre = new JPanel(new BorderLayout());
        titre.setOpaque(false);
        titre.setBorder(BorderFactory.createEmptyBorder(26, 40, 8, 40));
        JLabel titrePrincipal = new JLabel("STATISTIQUES", SwingConstants.CENTER);
        titrePrincipal.setFont(Theme.TITRE_FANTASY.deriveFont(28f));
        titrePrincipal.setForeground(Theme.OR);
        titre.add(titrePrincipal, BorderLayout.CENTER);
        add(titre, BorderLayout.NORTH);

        JPanel cadre = new PanneauCadre();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        Joueur joueur = gameState.getJoueur();
        int nombreCombats = gameState.getHistorique().getCombats().size();
        int nombreVictoires = joueur == null ? 0 : joueur.getVictoires();
        int nombreDefaites = joueur == null ? 0 : joueur.getDefaites();
        combats = valeur(String.valueOf(nombreCombats));
        victoires = valeur(String.valueOf(nombreVictoires));
        defaites = valeur(String.valueOf(nombreDefaites));
        taux = valeur(taux(nombreVictoires, nombreCombats));

        c.gridy = 0;
        cadre.add(ligne("COMBATS", combats), c);
        c.gridy = 1;
        cadre.add(ligne("VICTOIRES", victoires), c);
        c.gridy = 2;
        cadre.add(ligne("DÉFAITES", defaites), c);
        c.gridy = 3;
        cadre.add(ligne("TAUX DE VICTOIRE", taux), c);

        JScrollPane defilement = new JScrollPane(cadre,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Theme.styliserDefilement(defilement);
        defilement.setBorder(null);
        defilement.getViewport().setBorder(null);
        defilement.getViewport().setOpaque(false);
        defilement.getViewport().setBackground(Theme.FOND);
        add(defilement, BorderLayout.CENTER);

        JButton retour = Theme.creerBouton("Retour au menu");
        retour.setPreferredSize(new Dimension(210, 46));
        retour.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (listener != null) {
                    listener.retourDemandee();
                }
            }
        });
        JPanel bas = new JPanel();
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createEmptyBorder(8, 40, 16, 40));
        bas.add(retour);
        add(bas, BorderLayout.SOUTH);
    }

    /** @param listener contrôleur de navigation, ou {@code null} */
    public void setRetourListener(RetourListener listener) {
        this.listener = listener;
    }

    /** @return valeur affichée pour le nombre de combats */
    public String getCombats() {
        return combats.getText();
    }

    /** @return valeur affichée pour le nombre de victoires */
    public String getVictoires() {
        return victoires.getText();
    }

    /** @return valeur affichée pour le nombre de défaites */
    public String getDefaites() {
        return defaites.getText();
    }

    /** @return taux affiché, ou une chaîne vide s'il n'est pas calculable */
    public String getTauxVictoire() {
        return taux.getText();
    }

    /** Rafraîchit les valeurs depuis l'état partagé. */
    public void actualiser(GameState gameState) {
        Joueur joueur = gameState.getJoueur();
        int nombreCombats = gameState.getHistorique().getCombats().size();
        int nombreVictoires = joueur == null ? 0 : joueur.getVictoires();
        int nombreDefaites = joueur == null ? 0 : joueur.getDefaites();
        combats.setText(String.valueOf(nombreCombats));
        victoires.setText(String.valueOf(nombreVictoires));
        defaites.setText(String.valueOf(nombreDefaites));
        taux.setText(taux(nombreVictoires, nombreCombats));
    }

    private static String taux(int victoires, int combats) {
        if (combats <= 0) {
            return "—";
        }
        return String.format("%.0f %%", 100.0 * victoires / combats);
    }

    private static JLabel valeur(String texte) {
        JLabel label = new JLabel(texte, SwingConstants.RIGHT);
        label.setFont(Theme.SOUS_TITRE);
        label.setForeground(Theme.OR_CLAIR);
        return label;
    }

    private static JPanel ligne(String libelle, JLabel valeur) {
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);
        ligne.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JLabel titre = new JLabel(libelle);
        titre.setFont(Theme.PETIT);
        titre.setForeground(Theme.OR);
        ligne.add(titre, BorderLayout.WEST);
        ligne.add(valeur, BorderLayout.EAST);
        return ligne;
    }

    /** Cadre translucent cohérent avec le reste de l'interface. */
    private static class PanneauCadre extends JPanel {

        private static final long serialVersionUID = 1L;

        PanneauCadre() {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            int largeur = getWidth() - 5;
            int hauteur = getHeight() - 5;
            g.setColor(new Color(6, 6, 11, 210));
            g.fillRoundRect(2, 2, largeur, hauteur, 16, 16);
            g.setStroke(Theme.traitDore());
            g.setColor(Theme.OR);
            g.drawRoundRect(2, 2, largeur, hauteur, 16, 16);
            g.dispose();
        }
    }
}
