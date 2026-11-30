package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import combat.ResultatCombat;

/** Écran Swing de l'historique des combats enregistrés. */
public class HistoriquePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Contrat de navigation entre cet écran et le contrôleur principal. */
    public interface RetourListener {
        void retourDemandee();
    }

    private final DefaultListModel<String> modele;
    private final JLabel message;
    private RetourListener listener;

    /** Construit l'écran à partir de l'unique historique du GameState. */
    public HistoriquePanel(GameState gameState) {
        super(new BorderLayout(0, 0));
        if (gameState == null) {
            throw new IllegalArgumentException("L'etat de jeu est obligatoire.");
        }
        setOpaque(true);
        setBackground(Theme.FOND);

        JPanel titre = new JPanel(new BorderLayout());
        titre.setOpaque(false);
        titre.setBorder(BorderFactory.createEmptyBorder(26, 40, 8, 40));
        JLabel titrePrincipal = new JLabel("HISTORIQUE DES COMBATS", SwingConstants.CENTER);
        titrePrincipal.setFont(Theme.TITRE_FANTASY.deriveFont(28f));
        titrePrincipal.setForeground(Theme.OR);
        titre.add(titrePrincipal, BorderLayout.CENTER);
        add(titre, BorderLayout.NORTH);

        message = Theme.creerSousTitre("");
        message.setHorizontalAlignment(SwingConstants.CENTER);
        modele = new DefaultListModel<String>();
        JList<String> liste = new JList<String>(modele);
        liste.setFont(Theme.NORMAL);
        liste.setForeground(Theme.OR_CLAIR);
        liste.setBackground(new Color(12, 10, 18));
        JScrollPane defilement = new JScrollPane(liste,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        Theme.styliserDefilement(defilement);
        defilement.setBorder(BorderFactory.createEmptyBorder(10, 40, 0, 40));
        JPanel centre = new JPanel(new BorderLayout());
        centre.setOpaque(false);
        centre.add(message, BorderLayout.NORTH);
        centre.add(defilement, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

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

        actualiser(gameState);
    }

    /** @param listener contrôleur de navigation, ou {@code null} */
    public void setRetourListener(RetourListener listener) {
        this.listener = listener;
    }

    /** @return nombre de lignes affichées, une par combat enregistré */
    public int getNombreCombatsAffiches() {
        return modele.getSize();
    }

    /** @return ligne d'historique à l'index demandé */
    public String getCombatAffiche(int index) {
        return modele.getElementAt(index);
    }

    /** @return message affiché quand aucun combat n'est enregistré */
    public String getMessage() {
        return message.getText();
    }

    /** Rafraîchit la liste depuis l'unique historique de la session. */
    public void actualiser(GameState gameState) {
        modele.clear();
        for (ResultatCombat resultat : gameState.getHistorique().getCombats()) {
            modele.addElement(ligne(resultat));
        }
        if (modele.isEmpty()) {
            message.setText("Aucun combat enregistré pour le moment.");
        } else {
            message.setText("Combats enregistrés : " + modele.getSize());
        }
    }

    private static String ligne(ResultatCombat resultat) {
        return "Vainqueur : " + resultat.getVainqueur().getNom()
                + " | Vaincu : " + resultat.getPerdant().getNom()
                + " | Tours : " + resultat.getNombreTours()
                + " | " + resultat.getResume();
    }
}
