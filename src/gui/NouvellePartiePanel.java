package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import model.Arme;
import model.Personnage;
import model.TypePersonnage;

/**
 * Écran de création de personnage (Vue MVC).
 *
 * <p>Cette vue ne connaît que {@link TypePersonnage} (enum de présentation des
 * quatre classes) et le {@link Personnage} terminé qu'elle renvoie à son
 * {@link CreationListener}. Toute lecture des statistiques passe par
 * {@link ControleurCreation} et {@link ApercuCreation}.</p>
 */
public class NouvellePartiePanel extends JPanel implements ControleurCreation.Observateur {

    private static final long serialVersionUID = 1L;

    /** Contrat entre la vue de création et le contrôleur de navigation. */
    public interface CreationListener {
        void retourDemandee();

        void creationValidee(Personnage personnage);
    }

    private static final String[] LIBELLES_ARMES = {
        ControleurCreation.CONSERVER_ARME,
        "Epee longue (+5 attaque, +1 defense)",
        "Arc renforce (+4 attaque, +0 defense)",
        "Baton runique (+2 attaque, +3 defense)",
        ControleurCreation.ARME_PERSONNALISEE
    };

    private final BufferedImage fond;
    private final ControleurCreation controleur;
    private CreationListener listener;

    private final JTextField champNom;
    private final JToggleButton[] boutonsClasse;
    private final JComboBox<String> listeArmes;
    private final JTextField champNomArme;
    private final JSpinner spinnerAttaque;
    private final JSpinner spinnerDefense;
    private final JPanel panneauArmePersonnalisee;
    private final JButton[] cartesArmes;

    private final JLabel valeurClasse;
    private final JLabel valeurDescription;
    private final JLabel valeurPv;
    private final JLabel valeurAttaque;
    private final JLabel valeurDefense;
    private final JLabel valeurRessource;
    private final JLabel valeurArme;
    private final JTextArea zoneCompetences;
    private final JLabel valeurNom;
    private final JLabel message;

    /** Construit l'écran de création complet. */
    public NouvellePartiePanel() {
        super(new BorderLayout(0, 0));
        setOpaque(true);
        setBackground(Theme.FOND);
        fond = Theme.chargerImage("menu_background.png");
        controleur = new ControleurCreation(this);

        champNom = new JTextField(18);
        boutonsClasse = new JToggleButton[TypePersonnage.values().length];
        listeArmes = new JComboBox<String>(new DefaultComboBoxModel<String>(LIBELLES_ARMES));
        champNomArme = new JTextField("Epee legende", 14);
        spinnerAttaque = new JSpinner(new SpinnerNumberModel(0, 0,
                ControleurCreation.BONUS_ARME_MAX, 1));
        spinnerDefense = new JSpinner(new SpinnerNumberModel(0, 0,
                ControleurCreation.BONUS_ARME_MAX, 1));
        panneauArmePersonnalisee = new JPanel(new GridBagLayout());
        cartesArmes = new JButton[ControleurCreation.ARMES_CARTES.length];

        valeurClasse = new JLabel();
        valeurDescription = new JLabel();
        valeurPv = new JLabel();
        valeurAttaque = new JLabel();
        valeurDefense = new JLabel();
        valeurRessource = new JLabel();
        valeurArme = new JLabel();
        zoneCompetences = new JTextArea(4, 30);
        valeurNom = new JLabel();
        message = Theme.creerStatut("Renseignez un nom, une classe puis une arme.");

        // Styles communs posés avant l'assemblage : aucun composant ne garde
        // l'apparence claire du LookAndFeel Windows.
        Theme.styliserChamp(champNom);
        Theme.styliserChamp(champNomArme);
        Theme.styliserComboBox(listeArmes);
        Theme.styliserSpinner(spinnerAttaque);
        Theme.styliserSpinner(spinnerDefense);
        Theme.styliserZoneTexte(zoneCompetences);

        construireInterface();
        appliquerApercu(controleur.getApercu());
        rafraichirCartesArmes();
    }

    /** @return contrôleur utilisé par cette vue (utile pour les tests d'interface) */
    public ControleurCreation getControleur() {
        return controleur;
    }

    /** @return message courant affiché sous le formulaire */
    public String getMessage() {
        return message.getText();
    }

    /** @param listener contrôleur de navigation, ou {@code null} */
    public void setCreationListener(CreationListener listener) {
        this.listener = listener;
    }

    /**
     * Confirme une création réussie.
     *
     * <p>Le personnage est déjà conservé dans {@link GameState} par le
     * contrôleur principal, qui enchaîne immédiatement sur l'écran de combat.
     * Cette vue rafraîchit néanmoins son aperçu et son message : elle reste
     * prête à être réaffichée si le joueur revient créer un autre personnage.</p>
     */
    public void confirmerCreation() {
        controleur.definirNom(champNom.getText());
        rafraichirCartesArmes();
        ApercuCreation apercu = controleur.getApercu();
        appliquerApercu(apercu);
        message.setForeground(Theme.OR_CLAIR);
        message.setText("Personnage créé et conservé : " + apercu.getNom()
                + " (" + apercu.getClasse() + ", " + apercu.getArme()
                + "). Prêt pour le combat.");
    }

    private void construireInterface() {
        add(new PanneauTitre(), BorderLayout.NORTH);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.setBorder(BorderFactory.createEmptyBorder(10, 34, 8, 34));

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.gridx = 0;
        c.weightx = 1.0;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTH;
        c.insets = new Insets(0, 0, 0, 18);
        centre.add(construireFormulaire(), c);

        c.gridx = 1;
        c.weightx = 1.1;
        c.insets = new Insets(0, 18, 0, 0);
        centre.add(construireApercu(), c);

        // Le formulaire reste entièrement accessible même sur un écran bas :
        // la barre de défilement est le seul recours, pas un redimensionnement
        // manuel ni une découpe des champs.
        JScrollPane defilement = new JScrollPane(centre,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Theme.styliserDefilement(defilement);
        defilement.setBorder(null);
        defilement.getViewport().setBorder(null);
        defilement.getViewport().setBackground(Theme.FOND);
        add(defilement, BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createEmptyBorder(4, 34, 14, 34));
        bas.add(message, BorderLayout.NORTH);
        bas.add(construireBoutons(), BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);
    }

    private JPanel construireFormulaire() {
        JPanel formulaire = new PanneauCadre();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        c.gridy = 0;
        c.insets = new Insets(0, 0, 6, 0);
        formulaire.add(Theme.creerSousTitre("Nom du personnage"), c);

        c.gridy = 1;
        c.insets = new Insets(0, 0, 14, 0);
        champNom.setPreferredSize(new Dimension(260, 38));
        champNom.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent evenement) {
                controleur.definirNom(champNom.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent evenement) {
                controleur.definirNom(champNom.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent evenement) {
                controleur.definirNom(champNom.getText());
            }
        });
        formulaire.add(champNom, c);

        c.gridy = 2;
        c.insets = new Insets(0, 0, 8, 0);
        formulaire.add(Theme.creerSousTitre("Choisissez une classe"), c);

        JPanel classes = new JPanel(new GridBagLayout());
        classes.setOpaque(false);
        ButtonGroup groupe = new ButtonGroup();
        GridBagConstraints gc = new GridBagConstraints();
        gc.weightx = 1.0;
        gc.weighty = 0.0;
        gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(5, 7, 5, 7);
        for (int i = 0; i < boutonsClasse.length; i++) {
            final TypePersonnage type = TypePersonnage.values()[i];
            ImageIcon icone = Theme.chargerIcone(imageClasse(type));
            JToggleButton bouton = new JToggleButton(type.name(), icone);
            Theme.styliserBoutonClasse(bouton);
            bouton.setPreferredSize(new Dimension(124, 112));
            bouton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent evenement) {
                    controleur.definirType(type);
                    listeArmes.setSelectedIndex(0);
                    effacerMessage();
                }
            });
            boutonsClasse[i] = bouton;
            groupe.add(bouton);
            gc.gridx = i % 2;
            gc.gridy = i / 2;
            classes.add(bouton, gc);
        }
        boutonsClasse[0].setSelected(true);

        c.gridy = 3;
        c.insets = new Insets(0, 0, 14, 0);
        formulaire.add(classes, c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 6, 0);
        formulaire.add(Theme.creerSousTitre("Choisissez une arme"), c);

        listeArmes.setPreferredSize(new Dimension(360, 38));
        listeArmes.setVisible(false);
        listeArmes.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                appliquerChoixArme();
            }
        });
        c.gridy = 5;
        c.insets = new Insets(0, 0, 8, 0);
        formulaire.add(listeArmes, c);

        // Cartes visuelles : des JButton plutôt que des JToggleButton afin de
        // préserver le nombre historique de boutons de classe dans l'arbre.
        JPanel cartes = new JPanel(new GridLayout(0, 3, 8, 8));
        cartes.setOpaque(false);
        cartes.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
        for (int i = 0; i < cartesArmes.length; i++) {
            final int index = i;
            JButton carte = new JButton();
            carte.setUI(new BasicButtonUI());
            carte.setFont(Theme.PETIT);
            carte.setFocusPainted(false);
            carte.setOpaque(true);
            carte.setContentAreaFilled(true);
            carte.setHorizontalAlignment(SwingConstants.CENTER);
            carte.setPreferredSize(new Dimension(160, 92));
            carte.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent evenement) {
                    listeArmes.setSelectedIndex(index);
                    appliquerChoixArme();
                    effacerMessage();
                }
            });
            cartesArmes[i] = carte;
            cartes.add(carte);
        }
        c.gridy = 6;
        c.insets = new Insets(0, 0, 10, 0);
        formulaire.add(cartes, c);

        construireArmePersonnalisee();
        c.gridy = 7;
        c.insets = new Insets(0, 0, 0, 0);
        formulaire.add(panneauArmePersonnalisee, c);
        return formulaire;
    }

    private void construireArmePersonnalisee() {
        champNomArme.setPreferredSize(new Dimension(190, 38));
        spinnerAttaque.setPreferredSize(new Dimension(150, 38));
        spinnerDefense.setPreferredSize(new Dimension(150, 38));

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 4, 8);
        panneauArmePersonnalisee.add(labelPetit("Nom"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        panneauArmePersonnalisee.add(champNomArme, c);

        c.gridy = 1;
        c.gridx = 0;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0.0;
        panneauArmePersonnalisee.add(labelPetit("Attaque"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        panneauArmePersonnalisee.add(spinnerAttaque, c);

        c.gridy = 2;
        c.gridx = 0;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0.0;
        panneauArmePersonnalisee.add(labelPetit("Defense"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        panneauArmePersonnalisee.add(spinnerDefense, c);

        champNomArme.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent evenement) {
                appliquerChampsArme();
            }

            @Override
            public void removeUpdate(DocumentEvent evenement) {
                appliquerChampsArme();
            }

            @Override
            public void changedUpdate(DocumentEvent evenement) {
                appliquerChampsArme();
            }
        });
        spinnerAttaque.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent evenement) {
                appliquerChampsArme();
            }
        });
        spinnerDefense.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent evenement) {
                appliquerChampsArme();
            }
        });
        activerChampsArme(false);
    }

    private void appliquerChampsArme() {
        if (listeArmes.getSelectedIndex() != LIBELLES_ARMES.length - 1) {
            return;
        }
        try {
            controleur.definirArmePersonnalisee(champNomArme.getText(),
                    (Integer) spinnerAttaque.getValue(), (Integer) spinnerDefense.getValue());
            effacerMessage();
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void appliquerChoixArme() {
        int index = listeArmes.getSelectedIndex();
        activerChampsArme(index == LIBELLES_ARMES.length - 1);
        if (index == 0) {
            controleur.conserverArmeDeClasse();
        } else if (index > 0 && index < LIBELLES_ARMES.length - 1) {
            controleur.definirArmePredefinie(index - 1);
        } else {
            appliquerChampsArme();
        }
        effacerMessage();
    }

    private void activerChampsArme(boolean actif) {
        champNomArme.setEnabled(actif);
        spinnerAttaque.setEnabled(actif);
        spinnerDefense.setEnabled(actif);
    }

    private JPanel construireApercu() {
        JPanel apercu = new PanneauCadre();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        JLabel titreApercu = labelPetit("APERÇU DU COMBATTANT");
        titreApercu.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 0;
        c.insets = new Insets(0, 0, 10, 0);
        apercu.add(titreApercu, c);

        valeurNom.setFont(Theme.SOUS_TITRE);
        valeurNom.setForeground(Theme.OR_CLAIR);
        valeurNom.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 4, 0);
        apercu.add(valeurNom, c);

        valeurClasse.setFont(Theme.TITRE_FANTASY.deriveFont(24f));
        valeurClasse.setForeground(Theme.OR);
        valeurClasse.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 4, 0);
        apercu.add(valeurClasse, c);

        valeurDescription.setFont(Theme.PETIT);
        valeurDescription.setForeground(Theme.TEXTE_ATTENUE);
        valeurDescription.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 3;
        c.insets = new Insets(0, 6, 10, 6);
        apercu.add(valeurDescription, c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 10, 0);
        apercu.add(Theme.creerSeparateurOrne(), c);

        c.gridy = 5;
        c.insets = new Insets(0, 0, 4, 0);
        apercu.add(ligneStatistique("Points de vie", valeurPv), c);
        c.gridy = 6;
        apercu.add(ligneStatistique("Attaque", valeurAttaque), c);
        c.gridy = 7;
        apercu.add(ligneStatistique("Defense", valeurDefense), c);
        c.gridy = 8;
        apercu.add(ligneStatistique("Ressource", valeurRessource), c);
        c.gridy = 9;
        apercu.add(ligneStatistique("Arme", valeurArme), c);

        c.gridy = 10;
        c.insets = new Insets(10, 0, 4, 0);
        apercu.add(labelPetit("COMPETENCES"), c);

        zoneCompetences.setEditable(false);
        zoneCompetences.setLineWrap(true);
        zoneCompetences.setWrapStyleWord(true);
        JScrollPane defilement = new JScrollPane(zoneCompetences);
        Theme.styliserDefilement(defilement);
        c.gridy = 11;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1.0;
        c.insets = new Insets(0, 0, 0, 0);
        apercu.add(defilement, c);
        return apercu;
    }

    private JPanel ligneStatistique(String libelle, JLabel valeur) {
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);
        JLabel titre = labelPetit(libelle.toUpperCase());
        titre.setHorizontalAlignment(SwingConstants.LEFT);
        valeur.setFont(Theme.NORMAL);
        valeur.setForeground(Theme.OR_CLAIR);
        valeur.setHorizontalAlignment(SwingConstants.RIGHT);
        ligne.add(titre, BorderLayout.WEST);
        ligne.add(valeur, BorderLayout.EAST);
        return ligne;
    }

    private JPanel construireBoutons() {
        JPanel boutons = new JPanel(new GridBagLayout());
        boutons.setOpaque(false);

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

        JButton valider = Theme.creerBouton("Valider la creation");
        valider.setPreferredSize(new Dimension(230, 46));
        valider.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                try {
                    Personnage personnage = controleur.validerCreation();
                    if (listener != null) {
                        listener.creationValidee(personnage);
                    }
                } catch (IllegalArgumentException e) {
                    afficherErreur(e.getMessage());
                }
            }
        });

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weighty = 0.0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.CENTER;

        c.gridx = 0;
        c.weightx = 0.5;
        c.insets = new Insets(0, 0, 0, 14);
        boutons.add(retour, c);

        c.gridx = 1;
        c.weightx = 0.5;
        c.insets = new Insets(0, 14, 0, 0);
        boutons.add(valider, c);
        return boutons;
    }

    @Override
    public void apercuModifie(ApercuCreation apercu) {
        appliquerApercu(apercu);
        rafraichirCartesArmes();
    }

    private void appliquerApercu(ApercuCreation apercu) {
        valeurNom.setText(apercu.getNom().isEmpty() ? "Nouveau combattant" : apercu.getNom());
        valeurClasse.setText(apercu.getClasse());
        valeurDescription.setText(apercu.getDescription());
        valeurPv.setText(apercu.getPointsVie() + " / " + apercu.getPointsVieMax());
        valeurAttaque.setText(String.valueOf(apercu.getAttaque()));
        valeurDefense.setText(String.valueOf(apercu.getDefense()));
        valeurRessource.setText(apercu.getRessource());
        valeurArme.setText(apercu.getArme());

        StringBuilder texte = new StringBuilder();
        for (String competence : apercu.getCompetences()) {
            texte.append("• ").append(competence).append('\n');
        }
        zoneCompetences.setText(texte.toString());
        zoneCompetences.setCaretPosition(0);
    }

    private void afficherErreur(String texte) {
        message.setForeground(new Color(255, 130, 120));
        message.setText("Erreur : " + texte);
    }

    private void effacerMessage() {
        message.setForeground(Theme.OR_CLAIR);
        message.setText("Renseignez un nom, une classe puis une arme.");
    }

    /** Rafraîchit les cartes d'armes à partir de la source de vérité du contrôleur. */
    private void rafraichirCartesArmes() {
        int selection = controleur.getIndexArme();
        for (int i = 0; i < cartesArmes.length; i++) {
            Arme arme = controleur.armePourCarte(i);
            String titre = (arme == null) ? "Arme de la classe" : arme.getNom();
            int attaque = (arme == null) ? controleur.armePourCarte(0).getBonusAttaque()
                    : arme.getBonusAttaque();
            int defense = (arme == null) ? controleur.armePourCarte(0).getBonusDefense()
                    : arme.getBonusDefense();
            String description = (arme == null) ? "" : "";
            String texte = "<html><center><b>" + titre + "</b><br>"
                    + (i == 0 ? "⚔ " : i == 1 ? "➶ " : i == 2 ? "✦ " : i == 3 ? "✥ " : "✧ ")
                    + "<br>Attaque +" + attaque + " · Défense +" + defense
                    + (description.isEmpty() ? "" : "<br>" + description)
                    + "<br>" + (i == selection ? "✔ Sélectionnée" : "Choisir")
                    + "</center></html>";
            cartesArmes[i].setText(texte);
            cartesArmes[i].setToolTipText(titre + " : attaque +" + attaque
                    + ", défense +" + defense);
            appliquerEtatCarte(cartesArmes[i], i == selection);
        }
    }

    private static void appliquerEtatCarte(JButton carte, boolean selectionnee) {
        int epaisseur = selectionnee ? 3 : 2;
        int marge = selectionnee ? 4 : 5;
        carte.setBackground(selectionnee ? Theme.ROUGE_SURVOL : Theme.ROUGE_FONCE);
        carte.setForeground(selectionnee ? Theme.OR_CLAIR : Theme.TEXTE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        selectionnee ? Theme.OR_CLAIR : Theme.OR_SOMBRE, epaisseur),
                BorderFactory.createEmptyBorder(marge, marge, marge, marge)));
    }

    private static JLabel labelPetit(String texte) {
        JLabel label = new JLabel(texte);
        label.setFont(Theme.PETIT);
        label.setForeground(Theme.OR_CLAIR);
        return label;
    }

    /** @return cartes visuelles des armes, pour les tests d'interface */
    public JButton[] getCartesArmes() {
        return cartesArmes;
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
            g.drawImage(fond, (getWidth() - largeur) / 2, (getHeight() - hauteur) / 2,
                    largeur, hauteur, this);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(5, 5, 10, 170),
                0, getHeight(), new Color(3, 3, 7, 225)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setStroke(Theme.traitDore());
        g.setColor(new Color(Theme.OR.getRed(), Theme.OR.getGreen(), Theme.OR.getBlue(), 150));
        g.drawRect(14, 14, getWidth() - 29, getHeight() - 29);
        g.dispose();
    }

    /** En-tête de l'écran. */
    private static class PanneauTitre extends JPanel {

        private static final long serialVersionUID = 1L;

        PanneauTitre() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(26, 40, 8, 40));
            JLabel titre = new JLabel("NOUVELLE PARTIE", SwingConstants.CENTER);
            titre.setFont(Theme.TITRE_FANTASY.deriveFont(28f));
            titre.setForeground(Theme.OR);
            add(titre, BorderLayout.CENTER);
            JLabel sousTitre = Theme.creerSousTitre("Forgez votre combattant");
            add(sousTitre, BorderLayout.SOUTH);
        }
    }

    /** Cadre translucent à double liseré doré. */
    private static class PanneauCadre extends JPanel {

        private static final long serialVersionUID = 1L;

        PanneauCadre() {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int largeur = getWidth() - 5;
            int hauteur = getHeight() - 5;
            g.setColor(new Color(6, 6, 11, 210));
            g.fillRoundRect(2, 2, largeur, hauteur, 16, 16);
            g.setStroke(new BasicStroke(2f));
            g.setColor(Theme.OR);
            g.drawRoundRect(2, 2, largeur, hauteur, 16, 16);
            g.setColor(Theme.OR_SOMBRE);
            g.drawRoundRect(9, 9, largeur - 14, hauteur - 14, 12, 12);
            g.dispose();
        }
    }

    /** Utilitaire de mesure de texte pour les tests d'interface. */
    static int largeurTexte(JLabel label) {
        FontMetrics metriques = label.getFontMetrics(label.getFont());
        return metriques.stringWidth(label.getText());
    }
}
