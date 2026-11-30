package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.AlphaComposite;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.Timer;

import model.ActionCombat;
import model.Archer;
import model.Competence;
import model.Guerrier;
import model.Mage;
import model.Paladin;
import model.Personnage;

/**
 * Écran de combat (Vue MVC).
 *
 * <p>Cette vue ne connaît que les DTO {@link ApercuCombat} et
 * {@link EtatCombattant}. Les actions sont transmises au
 * {@link ControleurCombat}, qui seul dialogue avec le moteur de combat.</p>
 *
 * <p>L'arrière-plan est {@code background_forest.png}, dessiné en couverture
 * dans {@link #paintComponent(Graphics)} : l'image garde ses proportions, est
 * centrée et recadrée, puis est légèrement voilée pour préserver la lisibilité
 * des PV, des boutons et du journal. Le dessin étant recalculé à chaque
 * peinture, le rendu suit les redimensionnements de la fenêtre.</p>
 *
 * <p>La zone centrale est une scène transparente qui dessine les personnages
 * Fantasy HD en pied : {@code characters/warrior.png}, {@code mage.png},
 * {@code archer.png} ou {@code paladin.png} à gauche selon la classe du joueur,
 * et {@code characters/enemy.png} à droite. Les PNG possèdent un vrai canal
 * alpha : ils sont donc peints directement sur la forêt, sans cartes opaques,
 * avec conservation des proportions et interpolation de qualité.</p>
 *
 * <p>Deux actions sont animées sans modifier les règles métier : l'attaque et
 * la défense. Chacune possède une stratégie visuelle par classe concrète,
 * choisie depuis le personnage réel du joueur. L'attaque distingue la frappe
 * métallique du Guerrier, le projectile violet du Mage, la flèche de l'Archer
 * et le marteau sacré du Paladin ; la défense conserve la garde métallique, le
 * bouclier violet, l'esquive et l'aura sacrée. Toutes partagent le même
 * {@link Timer} Swing, les mêmes instants métier et la même durée : elles ne
 * bloquent jamais l'interface et ne recalculent jamais dégâts ni défense. Le
 * contrôleur est appelé une seule fois et les boutons restent verrouillés
 * jusqu'à la fin du mouvement.</p>
 */
public class CombatPanel extends JPanel implements ControleurCombat.Observateur {

    private static final long serialVersionUID = 1L;

    /** Contrat entre l'écran de combat et le contrôleur de navigation. */
    public interface RetourListener {
        void retourDemandee();
    }

    private final BufferedImage fond;
    // Le fond est redimensionné une seule fois par taille de fenêtre : le
    // redessinage à chaque frame de l'animation reste ainsi très léger.
    private BufferedImage fondEchelle;
    private int largeurFondCache = -1;
    private int hauteurFondCache = -1;
    private int decalageFondX;
    private int decalageFondY;

    private final ControleurCombat controleur;
    private RetourListener listener;

    /** Scène centrale : sprites HD du joueur (gauche) et de l'adversaire (droite). */
    private final SceneCombattants scene;

    private final PanneauCombattant panneauJoueur;
    private final PanneauCombattant panneauAdversaire;
    private final JLabel valeurTour;
    private final JLabel message;
    private final JLabel resultat;
    private final JTextArea journal;
    private JScrollPane defilementJournal;

    private final JButton boutonAttaquer;
    private final JButton boutonDefendre;
    private final JButton boutonCompetence;
    private final JButton boutonSoigner;
    private final JButton boutonRetour;

    /** Repères temporels de l'animation d'attaque, en millisecondes. */
    private static final int FIN_AVANCEE = 220;
    private static final int INSTANT_IMPACT = 360;
    private static final int FIN_IMPACT = 560;
    private static final int DUREE_ANIMATION = 900;

    /** Repères temporels de l'animation de défense, en millisecondes. */
    private static final int FIN_RECULE_DEFENSE = 220;
    private static final int INSTANT_GARDE_DEFENSE = 320;
    private static final int FIN_AURA_DEFENSE = 620;
    private static final int DUREE_ANIMATION_DEFENSE = 900;

    /** Repères de la réponse adverse, à l'intérieur de la même séquence. */
    private static final int DEBUT_ANIMATION_ENNEMI = 560;
    private static final int FIN_AVANCEE_ENNEMI = 120;
    private static final int INSTANT_IMPACT_ENNEMI = 180;
    private static final int FIN_IMPACT_ENNEMI = 280;

    private Timer timerAnimation;
    private long debutAnimation;
    private long dernierTickAnimation = -1;
    private boolean animationEnCours;

    // État d'attente propre à chaque combattant. Les deux horloges sont
    // indépendantes : une action suspend uniquement le personnage concerné,
    // l'autre continue de respirer et de bouger normalement.
    private long tempsIdleJoueur;
    private long tempsIdleAdversaire;
    private boolean idleJoueurSuspendu;
    private boolean idleAdversaireSuspendu;
    private EtatIdle idleJoueur = EtatIdle.repos(true, null);
    private EtatIdle idleAdversaire = EtatIdle.repos(true, null);
    // Styles déduits une seule fois des classes réelles, jamais rechargés.
    private StyleAttaque styleIdleJoueur;
    private StyleAttaque styleIdleAdversaire;
    /** Vrai après l'unique appel métier, attaque ou défense confondues. */
    private boolean impactEffectue;
    private ActionCombat actionAnimee;
    private ApercuCombat dernierApercu;
    private StyleDefense styleDefense;
    private StyleAttaque styleAttaque;
    private EtatAnimation etatAnimation = EtatAnimation.repos();

    /** Combattant actuellement représenté par la scène. */
    private CoteAnimation combattantActif = CoteAnimation.AUCUN;
    /** Style de la réponse adverse, déduit de la classe réelle de l'IA. */
    private StyleAttaque styleAttaqueAdversaire;
    private StyleDefense styleDefenseAdversaire;
    /** Compétence réellement utilisée par l'adversaire, jamais reconstruite ici. */
    private StyleSpecial styleSpecial = StyleSpecial.AUCUN;
    private ActionCombat actionAdversaireAnimee;
    private boolean impactEnnemiEffectue;
    /** Vrai quand la réponse IA est animée sans phase joueur préalable. */
    private boolean animationAdversaireSeule;

    // Phase joueur dédiée à la compétence signature. Elle reste distincte de
    // la réponse adverse : les deux effets peuvent coexister dans la même
    // séquence sans jamais se confondre ni se recalculer.
    private boolean animationSpecialJoueur;
    private StyleSpecial styleSpecialJoueur = StyleSpecial.AUCUN;
    private Competence competenceSpecialJoueur;
    private String nomCompetenceJoueur;

    /**
     * Aperçu publié par le contrôleur après l'action de l'IA. Les valeurs sont
     * déjà calculées par le moteur, mais leur affichage attend l'impact visuel.
     */
    private ApercuCombat apercuAdversaireEnAttente;

    /** Valeurs de départ et cibles des quatre barres pendant l'action. */
    private final int[] barresDepart = new int[4];
    private final int[] barresCible = new int[4];

    /**
     * Style visuel de la défense, sélectionné depuis la classe réelle du joueur.
     *
     * <p>Chaque constante ne décrit que des paramètres de dessin normalisés.
     * Aucune ne connaît le moteur de combat, le contrôleur ou le Timer : la
     * stratégie reste donc purement graphique et partage la séquence commune.</p>
     */
    public enum StyleDefense {

        /** Épée ou bouclier levés, contact métallique et étincelles. */
        GUERRIER {
            @Override
            ParametresDefense calculer(long temps) {
                if (temps < FIN_RECULE_DEFENSE) {
                    double p = easing((double) temps / FIN_RECULE_DEFENSE);
                    return new ParametresDefense().recule(p).garde(p);
                }
                if (temps < INSTANT_GARDE_DEFENSE) {
                    return new ParametresDefense().recule(1).garde(1);
                }
                if (temps < FIN_AURA_DEFENSE) {
                    double aura = temps < 560 ? 1
                            : (double) (FIN_AURA_DEFENSE - temps) / (FIN_AURA_DEFENSE - 560);
                    double contact = 1 - progression(temps, INSTANT_GARDE_DEFENSE, 460);
                    return new ParametresDefense().recule(1).garde(1).aura(aura)
                            .particules(true).blocage(contact).etincelles(contact);
                }
                double retour = easing(progression(temps, FIN_AURA_DEFENSE,
                        DUREE_ANIMATION_DEFENSE));
                return new ParametresDefense().recule(1 - retour).garde(1 - retour);
            }
        },

        /** Cercle d'invocation, bouclier violet et particules lumineuses. */
        MAGE {
            @Override
            ParametresDefense calculer(long temps) {
                if (temps < INSTANT_GARDE_DEFENSE) {
                    double cercle = 0.4 * easing(progression(temps, 120, 240))
                            + 0.6 * easing(progression(temps, 240, INSTANT_GARDE_DEFENSE));
                    return new ParametresDefense()
                            .recule(0.2 * easing((double) temps / FIN_RECULE_DEFENSE))
                            .garde(0.35 * easing((double) temps / FIN_RECULE_DEFENSE))
                            .cercle(cercle).particules(cercle > 0);
                }
                if (temps < 500) {
                    double aura = easing(progression(temps, 300, 380));
                    return new ParametresDefense().recule(0.2).garde(0.35)
                            .aura(aura).cercle(1).particules(true);
                }
                if (temps < FIN_AURA_DEFENSE) {
                    double p = 1 - easing(progression(temps, 500, FIN_AURA_DEFENSE));
                    return new ParametresDefense().recule(0.2 * p).garde(0.35 * p)
                            .aura(p).cercle(p).particules(p > 0);
                }
                return new ParametresDefense();
            }
        },

        /** Esquive latérale rapide, images rémanentes et retour immédiat. */
        ARCHER {
            @Override
            ParametresDefense calculer(long temps) {
                if (temps < 140) {
                    double p = easing((double) temps / 140);
                    return new ParametresDefense().translation(-p)
                            .afterimage(easing(progression(temps, 40, 140)))
                            .garde(0.25 * p);
                }
                if (temps < 300) {
                    double retour = easing(progression(temps, 140, 300));
                    return new ParametresDefense().translation(-(1 - retour))
                            .afterimage(1 - retour).garde(0.25 * (1 - retour));
                }
                if (temps < FIN_AURA_DEFENSE) {
                    return new ParametresDefense()
                            .garde(0.25 * (1 - easing(progression(temps, 300, FIN_AURA_DEFENSE))));
                }
                return new ParametresDefense();
            }
        },

        /** Bouclier levé, aura dorée et symbole sacré lumineux. */
        PALADIN {
            @Override
            ParametresDefense calculer(long temps) {
                if (temps < FIN_RECULE_DEFENSE) {
                    double p = easing((double) temps / FIN_RECULE_DEFENSE);
                    return new ParametresDefense().recule(0.25 * p).garde(p);
                }
                if (temps < 300) {
                    return new ParametresDefense().recule(0.25).garde(1)
                            .symbole(0.3 * easing(progression(temps, 260, 300)));
                }
                if (temps < 380) {
                    double p = easing(progression(temps, 300, 380));
                    return new ParametresDefense().recule(0.25).garde(1)
                            .aura(p).symbole(p).particules(p > 0);
                }
                if (temps < 520) {
                    return new ParametresDefense().recule(0.25).garde(1)
                            .aura(1).symbole(1).particules(true);
                }
                if (temps < FIN_AURA_DEFENSE) {
                    double p = 1 - easing(progression(temps, 520, FIN_AURA_DEFENSE));
                    return new ParametresDefense().recule(0.25 * p).garde(p)
                            .aura(p).symbole(p).particules(p > 0);
                }
                double retour = easing(progression(temps, FIN_AURA_DEFENSE,
                        DUREE_ANIMATION_DEFENSE));
                return new ParametresDefense().recule(0.25 * (1 - retour)).garde(1 - retour);
            }
        };

        /** @return style correspondant à la classe concrète, jamais à une chaîne */
        static StyleDefense pourPersonnage(Personnage personnage) {
            if (personnage instanceof Paladin) {
                return PALADIN;
            }
            if (personnage instanceof Guerrier) {
                return GUERRIER;
            }
            if (personnage instanceof Mage) {
                return MAGE;
            }
            if (personnage instanceof Archer) {
                return ARCHER;
            }
            return GUERRIER;
        }

        abstract ParametresDefense calculer(long temps);
    }

    /** Identifie le combattant que la scène représente pendant l'animation. */
    public enum CoteAnimation {
        /** Aucune action en cours. */
        AUCUN,
        /** Le joueur avance, frappe ou se défend. */
        JOUEUR,
        /** L'adversaire avance, frappe, se défend ou se soigne. */
        ADVERSAIRE
    }

    /**
     * Effet spécifique découlant de la compétence réellement utilisée par l'IA.
     *
     * <p>Le style est déduit de la classe concrète et de la compétence signature
     * du personnage adverse. Il ne recalcule ni dégâts, ni soin, ni cooldown :
     * il ne décrit que la forme de l'effet affiché.</p>
     */
    public enum StyleSpecial {
        /** Aucune compétence signature dans la réponse adverse. */
        AUCUN,
        /** Guerrier : onde de choc rouge et éclats d'acier. */
        COUP_PUISSANT,
        /** Mage : projectile de feu et explosion flamboyante. */
        BOULE_DE_FEU,
        /** Archer : trois flèches et trois impacts distincts. */
        TIR_MULTIPLE,
        /** Paladin : aura dorée de soin sur l'adversaire lui-même. */
        SOIN_SACRE;

        /** @return style correspondant à la classe et à la compétence réelles */
        static StyleSpecial pour(Personnage adversaire, Competence competence) {
            if (adversaire == null || competence == null) {
                return AUCUN;
            }
            String nom = competence.getNom();
            if (competence.estSoin()
                    || (adversaire instanceof Paladin && "Soin sacré".equals(nom))) {
                return SOIN_SACRE;
            }
            if (adversaire instanceof Mage && "Boule de feu".equals(nom)) {
                return BOULE_DE_FEU;
            }
            if (adversaire instanceof Archer && "Tir multiple".equals(nom)) {
                return TIR_MULTIPLE;
            }
            if (adversaire instanceof Guerrier && "Coup puissant".equals(nom)) {
                return COUP_PUISSANT;
            }
            return AUCUN;
        }
    }

    /** Paramètres graphiques normalisés de la réponse adverse. */
    private static final class ParametresEnnemi {

        private double avancee;
        private double preparation;
        private double frappe;
        private double projectile;
        private boolean projectileActif;
        private double explosion;
        private double garde;
        private double aura;
        private boolean particules;
        private double soin;
        private double reculeJoueur;
        private double flashJoueur;
        private boolean clignotementJoueur;

        ParametresEnnemi avancee(double valeur) {
            avancee = valeur;
            return this;
        }

        ParametresEnnemi preparation(double valeur) {
            preparation = valeur;
            return this;
        }

        ParametresEnnemi frappe(double valeur) {
            frappe = valeur;
            return this;
        }

        ParametresEnnemi projectile(double valeur) {
            projectile = valeur;
            return this;
        }

        ParametresEnnemi projectileActif(boolean valeur) {
            projectileActif = valeur;
            return this;
        }

        ParametresEnnemi explosion(double valeur) {
            explosion = valeur;
            return this;
        }

        ParametresEnnemi garde(double valeur) {
            garde = valeur;
            return this;
        }

        ParametresEnnemi aura(double valeur) {
            aura = valeur;
            return this;
        }

        ParametresEnnemi particules(boolean valeur) {
            particules = valeur;
            return this;
        }

        ParametresEnnemi soin(double valeur) {
            soin = valeur;
            return this;
        }

        ParametresEnnemi reculeJoueur(double valeur) {
            reculeJoueur = valeur;
            return this;
        }

        ParametresEnnemi flashJoueur(double valeur) {
            flashJoueur = valeur;
            return this;
        }

        ParametresEnnemi clignotementJoueur(boolean valeur) {
            clignotementJoueur = valeur;
            return this;
        }
    }

    /** Paramètres graphiques normalisés produits par un {@link StyleDefense}. */
    private static final class ParametresDefense {

        private double reculeJoueur;
        private double gardeJoueur;
        private double aura;
        private boolean particules;
        private double blocage;
        private double etincelles;
        private double cercleMagique;
        private double translationX;
        private double afterimage;
        private double symboleSacre;

        ParametresDefense recule(double valeur) {
            reculeJoueur = valeur;
            return this;
        }

        ParametresDefense garde(double valeur) {
            gardeJoueur = valeur;
            return this;
        }

        ParametresDefense aura(double valeur) {
            aura = valeur;
            return this;
        }

        ParametresDefense particules(boolean valeur) {
            particules = valeur;
            return this;
        }

        ParametresDefense blocage(double valeur) {
            blocage = valeur;
            return this;
        }

        ParametresDefense etincelles(double valeur) {
            etincelles = valeur;
            return this;
        }

        ParametresDefense cercle(double valeur) {
            cercleMagique = valeur;
            return this;
        }

        ParametresDefense translation(double valeur) {
            translationX = valeur;
            return this;
        }

        ParametresDefense afterimage(double valeur) {
            afterimage = valeur;
            return this;
        }

        ParametresDefense symbole(double valeur) {
            symboleSacre = valeur;
            return this;
        }
    }

    /**
     * Style visuel de l'attaque, sélectionné depuis la classe réelle du joueur.
     *
     * <p>Chaque constante produit des paramètres normalisés pour la scène. Elle
     * ne connaît ni le moteur, ni le contrôleur, ni le Timer : l'impact métier
     * reste unique et est toujours déclenché à {@link #INSTANT_IMPACT}.</p>
     */
    public enum StyleAttaque {

        /** Avancée, frappe d'épée, slash et étincelles métalliques. */
        GUERRIER {
            @Override
            ParametresAttaque calculer(long temps) {
                ParametresAttaque p = commun(temps);
                double preparation = temps < INSTANT_IMPACT
                        ? progression(temps, FIN_AVANCEE, INSTANT_IMPACT) : 0;
                double contact = temps >= INSTANT_IMPACT
                        ? Math.max(0, 1 - progression(temps, INSTANT_IMPACT, FIN_IMPACT)) : 0;
                return p.preparation(preparation).frappe(contact).etincelles(contact);
            }
        },

        /** Incantation, boule violette, projectile et impact magique. */
        MAGE {
            @Override
            ParametresAttaque calculer(long temps) {
                ParametresAttaque p = commun(temps);
                double incantation = temps < INSTANT_IMPACT
                        ? easing(progression(temps, 120, 300))
                        : Math.max(0, 1 - easing(progression(temps,
                                INSTANT_IMPACT, FIN_IMPACT)));
                p.avancee(p.avancee() * 0.18).balancier(0).preparation(incantation);
                if (temps >= 300 && temps <= INSTANT_IMPACT) {
                    p.projectile(progression(temps, 300, INSTANT_IMPACT))
                            .projectileActif(true);
                } else if (temps > INSTANT_IMPACT && temps < FIN_IMPACT) {
                    p.projectile(1);
                }
                return p;
            }
        },

        /** Tension d'arc, flèche visible, trajectoire et impact lumineux. */
        ARCHER {
            @Override
            ParametresAttaque calculer(long temps) {
                ParametresAttaque p = commun(temps);
                double tension = temps < INSTANT_IMPACT
                        ? easing(progression(temps, 160, 310))
                        : Math.max(0, 1 - easing(progression(temps,
                                INSTANT_IMPACT, FIN_IMPACT)));
                p.avancee(p.avancee() * 0.12).balancier(0).preparation(tension);
                if (temps >= 300 && temps <= INSTANT_IMPACT) {
                    p.projectile(progression(temps, 300, INSTANT_IMPACT))
                            .projectileActif(true);
                } else if (temps > INSTANT_IMPACT && temps < FIN_IMPACT) {
                    p.projectile(1);
                }
                return p;
            }
        },

        /** Marteau levé, charge dorée, frappe puissante et explosion sacrée. */
        PALADIN {
            @Override
            ParametresAttaque calculer(long temps) {
                ParametresAttaque p = commun(temps);
                double charge = temps < INSTANT_IMPACT
                        ? easing(progression(temps, 160, 340))
                        : Math.max(0, 1 - easing(progression(temps,
                                INSTANT_IMPACT, FIN_IMPACT)));
                double frappe = temps >= INSTANT_IMPACT && temps < FIN_IMPACT
                        ? 1 - easing(progression(temps, INSTANT_IMPACT, FIN_IMPACT)) : 0;
                return p.avancee(p.avancee() * 0.45).balancier(p.balancier() * 0.35)
                        .preparation(charge).frappe(frappe);
            }
        };

        /** @return style correspondant à la classe concrète, jamais à une chaîne */
        static StyleAttaque pourPersonnage(Personnage personnage) {
            // Paladin étend Guerrier : il doit donc être testé en premier.
            if (personnage instanceof Paladin) {
                return PALADIN;
            }
            if (personnage instanceof Guerrier) {
                return GUERRIER;
            }
            if (personnage instanceof Mage) {
                return MAGE;
            }
            if (personnage instanceof Archer) {
                return ARCHER;
            }
            return GUERRIER;
        }

        /**
         * Base temporelle commune : les repères métier et la durée ne changent
         * jamais, seul le dessin se spécialise ensuite.
         */
        private static ParametresAttaque commun(long temps) {
            double avancee;
            if (temps < FIN_AVANCEE) {
                avancee = easing((double) temps / FIN_AVANCEE);
            } else if (temps < INSTANT_IMPACT + 60) {
                avancee = 1;
            } else {
                avancee = 1 - easing(progression(temps, INSTANT_IMPACT + 60,
                        DUREE_ANIMATION));
            }

            double balancier;
            if (temps < FIN_AVANCEE) {
                balancier = 0;
            } else if (temps < INSTANT_IMPACT) {
                balancier = progression(temps, FIN_AVANCEE, INSTANT_IMPACT);
            } else {
                balancier = temps < FIN_IMPACT
                        ? Math.max(0, 1 - progression(temps, INSTANT_IMPACT, FIN_IMPACT)) : 0;
            }

            double flash = 0;
            double recul = 0;
            boolean clignotement = false;
            if (temps >= INSTANT_IMPACT && temps < FIN_IMPACT) {
                double proportion = (double) (temps - INSTANT_IMPACT)
                        / (FIN_IMPACT - INSTANT_IMPACT);
                flash = 1 - proportion;
                recul = Math.sin(proportion * Math.PI);
                clignotement = ((temps - INSTANT_IMPACT) / 70) % 2 == 0;
            }
            return new ParametresAttaque().avancee(avancee).balancier(balancier)
                    .flash(flash).recul(recul).clignotement(clignotement)
                    .explosion(flash);
        }

        abstract ParametresAttaque calculer(long temps);
    }

    /** Paramètres graphiques normalisés produits par un {@link StyleAttaque}. */
    private static final class ParametresAttaque {

        private double avancee;
        private double balancier;
        private double flash;
        private double recul;
        private boolean clignotement;
        private double preparation;
        private double frappe;
        private double etincelles;
        private double projectile;
        private boolean projectileActif;
        private double explosion;

        ParametresAttaque avancee(double valeur) {
            avancee = valeur;
            return this;
        }

        ParametresAttaque balancier(double valeur) {
            balancier = valeur;
            return this;
        }

        ParametresAttaque flash(double valeur) {
            flash = valeur;
            return this;
        }

        ParametresAttaque recul(double valeur) {
            recul = valeur;
            return this;
        }

        ParametresAttaque clignotement(boolean valeur) {
            clignotement = valeur;
            return this;
        }

        ParametresAttaque preparation(double valeur) {
            preparation = valeur;
            return this;
        }

        ParametresAttaque frappe(double valeur) {
            frappe = valeur;
            return this;
        }

        ParametresAttaque etincelles(double valeur) {
            etincelles = valeur;
            return this;
        }

        ParametresAttaque projectile(double valeur) {
            projectile = valeur;
            return this;
        }

        ParametresAttaque projectileActif(boolean valeur) {
            projectileActif = valeur;
            return this;
        }

        ParametresAttaque explosion(double valeur) {
            explosion = valeur;
            return this;
        }

        double avancee() {
            return avancee;
        }

        double balancier() {
            return balancier;
        }

        double preparation() {
            return preparation;
        }

        double frappe() {
            return frappe;
        }

        double etincelles() {
            return etincelles;
        }

        double projectile() {
            return projectile;
        }

        boolean projectileActif() {
            return projectileActif;
        }

        double explosion() {
            return explosion;
        }
    }

    /**
     * Paramètres graphiques de la compétence signature jouée par le joueur.
     *
     * <p>Ils ne contiennent aucun résultat de combat : préparation, vol et
     * impact sont seulement des progressions normalisées entre 0 et 1.</p>
     */
    private static final class ParametresSpecialJoueur {

        private double avancee;
        private double preparation;
        private double frappe;
        private double projectile;
        private boolean projectileActif;
        private double explosion;
        private double soin;
        private double aura;
        private double reculAdversaire;
        private double flashAdversaire;
        private boolean clignotementAdversaire;

        ParametresSpecialJoueur avancee(double valeur) {
            avancee = valeur;
            return this;
        }

        ParametresSpecialJoueur preparation(double valeur) {
            preparation = valeur;
            return this;
        }

        ParametresSpecialJoueur frappe(double valeur) {
            frappe = valeur;
            return this;
        }

        ParametresSpecialJoueur projectile(double valeur) {
            projectile = valeur;
            return this;
        }

        ParametresSpecialJoueur projectileActif(boolean valeur) {
            projectileActif = valeur;
            return this;
        }

        ParametresSpecialJoueur explosion(double valeur) {
            explosion = valeur;
            return this;
        }

        ParametresSpecialJoueur soin(double valeur) {
            soin = valeur;
            return this;
        }

        ParametresSpecialJoueur aura(double valeur) {
            aura = valeur;
            return this;
        }

        ParametresSpecialJoueur reculAdversaire(double valeur) {
            reculAdversaire = valeur;
            return this;
        }

        ParametresSpecialJoueur flashAdversaire(double valeur) {
            flashAdversaire = valeur;
            return this;
        }

        ParametresSpecialJoueur clignotementAdversaire(boolean valeur) {
            clignotementAdversaire = valeur;
            return this;
        }

        ParametresSpecialJoueur copie() {
            return new ParametresSpecialJoueur()
                    .avancee(avancee).preparation(preparation).frappe(frappe)
                    .projectile(projectile).projectileActif(projectileActif)
                    .explosion(explosion).soin(soin).aura(aura)
                    .reculAdversaire(reculAdversaire).flashAdversaire(flashAdversaire)
                    .clignotementAdversaire(clignotementAdversaire);
        }
    }

    /**
     * Instantané immutable de l'animation, exposé aux tests d'interface.
     *
     * <p>Les valeurs d'attaque et de défense sont normalisées entre 0 et 1.
     * Elles décrivent uniquement le dessin : elles ne modifient jamais le
     * modèle, en particulier la durée réelle de {@code enDefense}.</p>
     */
    public static final class EtatAnimation {

        private final StyleDefense styleDefense;
        private final StyleAttaque styleAttaque;
        private final ActionCombat action;
        private final boolean enCours;
        private final boolean impactEffectue;
        private final boolean impactEnnemiEffectue;
        private final double avancee;
        private final double balancier;
        private final double flash;
        private final double recul;
        private final boolean clignotement;
        private final double reculeJoueur;
        private final double gardeJoueur;
        private final double auraDefense;
        private final boolean particulesDefense;
        private final double blocage;
        private final double etincelles;
        private final double cercleMagique;
        private final double translationX;
        private final double afterimage;
        private final double symboleSacre;
        private final double preparation;
        private final double frappe;
        private final double etincellesAttaque;
        private final double projectile;
        private final boolean projectileActif;
        private final double explosion;
        private final CoteAnimation combattantActif;
        private final StyleSpecial styleSpecial;
        private final ActionCombat actionAdversaire;
        private final StyleAttaque styleAttaqueAdversaire;
        private final StyleDefense styleDefenseAdversaire;
        private final double avanceeAdversaire;
        private final double preparationAdversaire;
        private final double frappeAdversaire;
        private final double projectileAdversaire;
        private final boolean projectileAdversaireActif;
        private final double explosionAdversaire;
        private final double gardeAdversaire;
        private final double auraAdversaire;
        private final boolean particulesAdversaire;
        private final double soinAdversaire;
        private final double reculeJoueurImpact;
        private final double flashJoueur;
        private final boolean clignotementJoueur;
        private final EtatIdle idleJoueur;
        private final EtatIdle idleAdversaire;

        private final StyleSpecial styleSpecialJoueur;
        private final String nomCompetenceJoueur;
        private final double avanceeSpecialJoueur;
        private final double preparationSpecialJoueur;
        private final double frappeSpecialJoueur;
        private final double projectileSpecialJoueur;
        private final boolean projectileSpecialJoueurActif;
        private final double explosionSpecialJoueur;
        private final double soinJoueur;
        private final double auraSpecialJoueur;
        private final double reculAdversaireSpecial;
        private final double flashAdversaireSpecial;
        private final boolean clignotementAdversaireSpecial;

        private EtatAnimation(StyleDefense styleDefense, StyleAttaque styleAttaque,
                              ActionCombat action, boolean enCours, boolean impactEffectue,
                              boolean impactEnnemiEffectue,
                              double avancee, double balancier, double flash, double recul,
                              boolean clignotement, ParametresDefense defense,
                              ParametresAttaque attaque, CoteAnimation combattantActif,
                              StyleSpecial styleSpecial, ActionCombat actionAdversaire,
                              StyleAttaque styleAttaqueAdversaire,
                              StyleDefense styleDefenseAdversaire,
                              ParametresEnnemi ennemi,
                              StyleSpecial styleSpecialJoueur,
                              ParametresSpecialJoueur specialJoueur,
                              String nomCompetenceJoueur,
                              EtatIdle idleJoueur, EtatIdle idleAdversaire) {
            this.styleDefense = styleDefense;
            this.styleAttaque = styleAttaque;
            this.action = action;
            this.enCours = enCours;
            this.impactEffectue = impactEffectue;
            this.impactEnnemiEffectue = impactEnnemiEffectue;
            this.avancee = avancee;
            this.balancier = balancier;
            this.flash = flash;
            this.recul = recul;
            this.clignotement = clignotement;
            this.reculeJoueur = defense.reculeJoueur;
            this.gardeJoueur = defense.gardeJoueur;
            this.auraDefense = defense.aura;
            this.particulesDefense = defense.particules;
            this.blocage = defense.blocage;
            this.etincelles = defense.etincelles;
            this.cercleMagique = defense.cercleMagique;
            this.translationX = defense.translationX;
            this.afterimage = defense.afterimage;
            this.symboleSacre = defense.symboleSacre;
            this.preparation = attaque.preparation;
            this.frappe = attaque.frappe;
            this.etincellesAttaque = attaque.etincelles;
            this.projectile = attaque.projectile;
            this.projectileActif = attaque.projectileActif;
            this.explosion = attaque.explosion;
            this.combattantActif = combattantActif == null ? CoteAnimation.AUCUN : combattantActif;
            this.styleSpecial = styleSpecial == null ? StyleSpecial.AUCUN : styleSpecial;
            this.actionAdversaire = actionAdversaire;
            this.styleAttaqueAdversaire = styleAttaqueAdversaire;
            this.styleDefenseAdversaire = styleDefenseAdversaire;
            this.avanceeAdversaire = ennemi.avancee;
            this.preparationAdversaire = ennemi.preparation;
            this.frappeAdversaire = ennemi.frappe;
            this.projectileAdversaire = ennemi.projectile;
            this.projectileAdversaireActif = ennemi.projectileActif;
            this.explosionAdversaire = ennemi.explosion;
            this.gardeAdversaire = ennemi.garde;
            this.auraAdversaire = ennemi.aura;
            this.particulesAdversaire = ennemi.particules;
            this.soinAdversaire = ennemi.soin;
            this.reculeJoueurImpact = ennemi.reculeJoueur;
            this.flashJoueur = ennemi.flashJoueur;
            this.clignotementJoueur = ennemi.clignotementJoueur;
            this.idleJoueur = idleJoueur == null ? EtatIdle.repos(true, null) : idleJoueur;
            this.idleAdversaire = idleAdversaire == null
                    ? EtatIdle.repos(true, null) : idleAdversaire;
            this.styleSpecialJoueur = styleSpecialJoueur == null
                    ? StyleSpecial.AUCUN : styleSpecialJoueur;
            this.nomCompetenceJoueur = nomCompetenceJoueur;
            ParametresSpecialJoueur special = specialJoueur == null
                    ? new ParametresSpecialJoueur() : specialJoueur;
            this.avanceeSpecialJoueur = special.avancee;
            this.preparationSpecialJoueur = special.preparation;
            this.frappeSpecialJoueur = special.frappe;
            this.projectileSpecialJoueur = special.projectile;
            this.projectileSpecialJoueurActif = special.projectileActif;
            this.explosionSpecialJoueur = special.explosion;
            this.soinJoueur = special.soin;
            this.auraSpecialJoueur = special.aura;
            this.reculAdversaireSpecial = special.reculAdversaire;
            this.flashAdversaireSpecial = special.flashAdversaire;
            this.clignotementAdversaireSpecial = special.clignotementAdversaire;
        }

        private ParametresSpecialJoueur parametresSpecialJoueur() {
            return new ParametresSpecialJoueur()
                    .avancee(avanceeSpecialJoueur).preparation(preparationSpecialJoueur)
                    .frappe(frappeSpecialJoueur).projectile(projectileSpecialJoueur)
                    .projectileActif(projectileSpecialJoueurActif)
                    .explosion(explosionSpecialJoueur).soin(soinJoueur)
                    .aura(auraSpecialJoueur).reculAdversaire(reculAdversaireSpecial)
                    .flashAdversaire(flashAdversaireSpecial)
                    .clignotementAdversaire(clignotementAdversaireSpecial);
        }

        /** Instantané de la compétence signature en cours côté joueur. */
        static EtatAnimation specialJoueur(ActionCombat action, StyleSpecial style,
                                           String nomCompetence,
                                           ParametresSpecialJoueur parametres,
                                           boolean impactEffectue) {
            return new EtatAnimation(null, null, action,
                    true, impactEffectue, false,
                    0, 0, 0, 0, false, new ParametresDefense(),
                    new ParametresAttaque(), CoteAnimation.JOUEUR, StyleSpecial.AUCUN,
                    null, null, null, new ParametresEnnemi(),
                    style, parametres, nomCompetence,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        static EtatAnimation repos() {
            return new EtatAnimation(null, null, null, false, false, false,
                    0, 0, 0, 0, false,
                    new ParametresDefense(), new ParametresAttaque(), CoteAnimation.AUCUN,
                    StyleSpecial.AUCUN, null, null, null, new ParametresEnnemi(),
                    StyleSpecial.AUCUN, new ParametresSpecialJoueur(), null,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        static EtatAnimation repos(ActionCombat action, StyleDefense styleDefense) {
            return repos(action, styleDefense, null);
        }

        static EtatAnimation repos(ActionCombat action, StyleDefense styleDefense,
                                   StyleAttaque styleAttaque) {
            return new EtatAnimation(styleDefense, styleAttaque, action, false, false, false,
                    0, 0, 0, 0, false, new ParametresDefense(), new ParametresAttaque(),
                    CoteAnimation.AUCUN, StyleSpecial.AUCUN, null, null, null,
                    new ParametresEnnemi(),
                    StyleSpecial.AUCUN, new ParametresSpecialJoueur(), null,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        static EtatAnimation attaque(StyleAttaque styleAttaque, boolean enCours,
                                     boolean impactEffectue, ParametresAttaque attaque) {
            return new EtatAnimation(null, styleAttaque, ActionCombat.ATTAQUER,
                    enCours, impactEffectue, false, attaque.avancee, attaque.balancier,
                    attaque.flash, attaque.recul, attaque.clignotement,
                    new ParametresDefense(), attaque, CoteAnimation.JOUEUR,
                    StyleSpecial.AUCUN, null, null, null, new ParametresEnnemi(),
                    StyleSpecial.AUCUN, new ParametresSpecialJoueur(), null,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        static EtatAnimation defense(StyleDefense styleDefense, boolean enCours,
                                     boolean impactEffectue, ParametresDefense parametres) {
            return new EtatAnimation(styleDefense, null, ActionCombat.DEFENDRE, enCours,
                    impactEffectue, false, 0, 0, 0, 0, false, parametres,
                    new ParametresAttaque(), CoteAnimation.JOUEUR, StyleSpecial.AUCUN,
                    null, null, null, new ParametresEnnemi(),
                    StyleSpecial.AUCUN, new ParametresSpecialJoueur(), null,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        static EtatAnimation adverse(ActionCombat actionJoueur, StyleAttaque styleAttaque,
                                     StyleDefense styleDefense, boolean impactEffectue,
                                     ActionCombat actionAdversaire, StyleSpecial styleSpecial,
                                     StyleAttaque styleAttaqueAdversaire,
                                     StyleDefense styleDefenseAdversaire,
                                     ParametresEnnemi ennemi, boolean impactEnnemiEffectue) {
            return new EtatAnimation(styleDefense, styleAttaque, actionJoueur, true,
                    impactEffectue, impactEnnemiEffectue,
                    0, 0, 0, 0, false, new ParametresDefense(),
                    new ParametresAttaque(), CoteAnimation.ADVERSAIRE, styleSpecial,
                    actionAdversaire, styleAttaqueAdversaire, styleDefenseAdversaire, ennemi,
                    StyleSpecial.AUCUN, new ParametresSpecialJoueur(), null,
                    EtatIdle.repos(true, null), EtatIdle.repos(true, null));
        }

        /** Conserve les effets joueur déjà calculés et y ajoute la réponse IA. */
        EtatAnimation avecReponse(ActionCombat actionAdversaire, StyleSpecial styleSpecial,
                                  StyleAttaque styleAttaqueAdversaire,
                                  StyleDefense styleDefenseAdversaire,
                                  ParametresEnnemi ennemi, boolean impactEnnemiEffectue) {
            ParametresDefense defense = new ParametresDefense()
                    .recule(reculeJoueur).garde(gardeJoueur).aura(auraDefense)
                    .particules(particulesDefense).blocage(blocage)
                    .etincelles(etincelles).cercle(cercleMagique)
                    .translation(translationX).afterimage(afterimage)
                    .symbole(symboleSacre);
            ParametresAttaque attaque = new ParametresAttaque()
                    .avancee(avancee).balancier(balancier).flash(flash).recul(recul)
                    .clignotement(clignotement).preparation(preparation)
                    .frappe(frappe).etincelles(etincellesAttaque)
                    .projectile(projectile).projectileActif(projectileActif)
                    .explosion(explosion);
            return new EtatAnimation(styleDefense, styleAttaque, action, true,
                    impactEffectue, impactEnnemiEffectue, avancee, balancier, flash, recul,
                    clignotement, defense, attaque, CoteAnimation.ADVERSAIRE, styleSpecial,
                    actionAdversaire, styleAttaqueAdversaire, styleDefenseAdversaire, ennemi,
                    styleSpecialJoueur, parametresSpecialJoueur(), nomCompetenceJoueur,
                    idleJoueur, idleAdversaire);
        }

        /** Remplace uniquement les instantanés d'attente, sans toucher à l'action. */
        EtatAnimation avecIdle(EtatIdle joueur, EtatIdle adversaire) {
            ParametresDefense defense = new ParametresDefense()
                    .recule(reculeJoueur).garde(gardeJoueur).aura(auraDefense)
                    .particules(particulesDefense).blocage(blocage)
                    .etincelles(etincelles).cercle(cercleMagique)
                    .translation(translationX).afterimage(afterimage)
                    .symbole(symboleSacre);
            ParametresAttaque attaque = new ParametresAttaque()
                    .avancee(avancee).balancier(balancier).flash(flash).recul(recul)
                    .clignotement(clignotement).preparation(preparation)
                    .frappe(frappe).etincelles(etincellesAttaque)
                    .projectile(projectile).projectileActif(projectileActif)
                    .explosion(explosion);
            ParametresEnnemi ennemi = new ParametresEnnemi()
                    .avancee(avanceeAdversaire).preparation(preparationAdversaire)
                    .frappe(frappeAdversaire).projectile(projectileAdversaire)
                    .projectileActif(projectileAdversaireActif)
                    .explosion(explosionAdversaire).garde(gardeAdversaire)
                    .aura(auraAdversaire).particules(particulesAdversaire)
                    .soin(soinAdversaire).reculeJoueur(reculeJoueurImpact)
                    .flashJoueur(flashJoueur).clignotementJoueur(clignotementJoueur);
            return new EtatAnimation(styleDefense, styleAttaque, action, enCours,
                    impactEffectue, impactEnnemiEffectue, avancee, balancier, flash, recul,
                    clignotement, defense, attaque, combattantActif, styleSpecial,
                    actionAdversaire, styleAttaqueAdversaire, styleDefenseAdversaire, ennemi,
                    styleSpecialJoueur, parametresSpecialJoueur(), nomCompetenceJoueur,
                    joueur, adversaire);
        }

        /** @return état d'attente du joueur */
        public EtatIdle getIdleJoueur() {
            return idleJoueur;
        }

        /** @return état d'attente de l'adversaire */
        public EtatIdle getIdleAdversaire() {
            return idleAdversaire;
        }

        /** @return {@code true} si l'attente du joueur n'est pas suspendue */
        public boolean isIdleJoueurActif() {
            return idleJoueur.isActif();
        }

        /** @return {@code true} si l'attente de l'adversaire n'est pas suspendue */
        public boolean isIdleAdversaireActif() {
            return idleAdversaire.isActif();
        }

        public boolean isEnCours() {
            return enCours;
        }

        /** @return {@code true} quand l'impact de la réponse adverse est affiché */
        public boolean isImpactEnnemiEffectue() {
            return impactEnnemiEffectue;
        }

        /** @return combattant actuellement animé */
        public CoteAnimation getCombattantActif() {
            return combattantActif;
        }

        /** @return action réellement jouée par l'adversaire, ou {@code null} */
        public ActionCombat getActionAdversaire() {
            return actionAdversaire;
        }

        /** @return effet spécifique de la compétence adverse, ou {@code AUCUN} */
        public StyleSpecial getStyleSpecial() {
            return styleSpecial;
        }

        /** @return effet spécifique de la compétence jouée par le joueur */
        public StyleSpecial getStyleSpecialJoueur() {
            return styleSpecialJoueur;
        }

        /** @return nom réel de la compétence jouée par le joueur, ou {@code null} */
        public String getNomCompetenceJoueur() {
            return nomCompetenceJoueur;
        }

        /** @return avancée du joueur pendant sa compétence, normalisée */
        public double getAvanceeSpecialJoueur() {
            return avanceeSpecialJoueur;
        }

        /** @return préparation ou incantation de la compétence joueur */
        public double getPreparationSpecialJoueur() {
            return preparationSpecialJoueur;
        }

        /** @return intensité de la frappe de la compétence joueur */
        public double getFrappeSpecialJoueur() {
            return frappeSpecialJoueur;
        }

        /** @return progression du projectile de la compétence joueur */
        public double getProjectileSpecialJoueur() {
            return projectileSpecialJoueur;
        }

        /** @return {@code true} pendant le vol du projectile joueur */
        public boolean isProjectileSpecialJoueurActif() {
            return projectileSpecialJoueurActif;
        }

        /** @return intensité de l'impact de la compétence joueur */
        public double getExplosionSpecialJoueur() {
            return explosionSpecialJoueur;
        }

        /** @return intensité de l'aura de soin ou d'incantation du joueur */
        public double getSoinJoueur() {
            return soinJoueur;
        }

        /** @return intensité de l'aura lumineuse du joueur */
        public double getAuraSpecialJoueur() {
            return auraSpecialJoueur;
        }

        /** @return recul de l'adversaire sous l'effet joueur, normalisé */
        public double getReculAdversaireSpecial() {
            return reculAdversaireSpecial;
        }

        /** @return flash d'impact sur l'adversaire, normalisé */
        public double getFlashAdversaireSpecial() {
            return flashAdversaireSpecial;
        }

        /** @return {@code true} pendant le clignotement de l'adversaire blessé */
        public boolean isClignotementAdversaireSpecial() {
            return clignotementAdversaireSpecial;
        }

        /** @return style d'attaque déduit de la classe réelle de l'adversaire */
        public StyleAttaque getStyleAttaqueAdversaire() {
            return styleAttaqueAdversaire;
        }

        /** @return style de défense déduit de la classe réelle de l'adversaire */
        public StyleDefense getStyleDefenseAdversaire() {
            return styleDefenseAdversaire;
        }

        /** @return avancée de l'adversaire vers le joueur, normalisée */
        public double getAvanceeAdversaire() {
            return avanceeAdversaire;
        }

        /** @return préparation de l'arme ou du sort adverse, normalisée */
        public double getPreparationAdversaire() {
            return preparationAdversaire;
        }

        /** @return intensité de la frappe adverse */
        public double getFrappeAdversaire() {
            return frappeAdversaire;
        }

        /** @return progression du projectile adverse entre 0 et 1 */
        public double getProjectileAdversaire() {
            return projectileAdversaire;
        }

        /** @return {@code true} tant que le projectile adverse est en vol */
        public boolean isProjectileAdversaireActif() {
            return projectileAdversaireActif;
        }

        /** @return intensité de l'impact produit sur le joueur */
        public double getExplosionAdversaire() {
            return explosionAdversaire;
        }

        /** @return intensité de la garde adverse */
        public double getGardeAdversaire() {
            return gardeAdversaire;
        }

        /** @return intensité de l'aura de protection ou de soin adverse */
        public double getAuraAdversaire() {
            return auraAdversaire;
        }

        /** @return {@code true} pendant les particules de l'adversaire */
        public boolean isParticulesAdversaire() {
            return particulesAdversaire;
        }

        /** @return intensité de l'aura de soin de l'adversaire */
        public double getSoinAdversaire() {
            return soinAdversaire;
        }

        /** @return recul du joueur sous le coup adverse, normalisé */
        public double getReculeJoueurImpact() {
            return reculeJoueurImpact;
        }

        /** @return flash d'impact sur le joueur, normalisé */
        public double getFlashJoueur() {
            return flashJoueur;
        }

        /** @return {@code true} pendant le clignotement du joueur blessé */
        public boolean isClignotementJoueur() {
            return clignotementJoueur;
        }

        /** @return action à l'origine de l'animation, ou {@code null} au repos */
        public ActionCombat getAction() {
            return action;
        }

        /** @return style graphique de la défense, ou {@code null} pour l'attaque */
        public StyleDefense getStyleDefense() {
            return styleDefense;
        }

        /** @return style graphique de l'attaque, ou {@code null} pour la défense */
        public StyleAttaque getStyleAttaque() {
            return styleAttaque;
        }

        /** @return {@code true} après l'unique appel métier de l'action animée */
        public boolean isActionEffectuee() {
            return impactEffectue;
        }

        public boolean isImpactEffectue() {
            return impactEffectue;
        }

        public double getAvancee() {
            return avancee;
        }

        public double getBalancier() {
            return balancier;
        }

        public double getFlash() {
            return flash;
        }

        public double getRecul() {
            return recul;
        }

        public boolean isClignotement() {
            return clignotement;
        }

        /** @return recule du joueur pendant la défense, normalisé */
        public double getReculeJoueur() {
            return reculeJoueur;
        }

        /** @return élévation de l'arme ou du bouclier pendant la défense */
        public double getGarde() {
            return gardeJoueur;
        }

        /** @return intensité de l'aura ou du bouclier, normalisée */
        public double getAura() {
            return auraDefense;
        }

        /** @return {@code true} pendant l'affichage des éclats lumineux */
        public boolean isParticulesDefense() {
            return particulesDefense;
        }

        /** @return intensité du contact métallique du Guerrier */
        public double getBlocage() {
            return blocage;
        }

        /** @return intensité des étincelles du Guerrier */
        public double getEtincelles() {
            return etincelles;
        }

        /** @return intensité du cercle magique du Mage */
        public double getCercleMagique() {
            return cercleMagique;
        }

        /** @return déplacement latéral de l'Archer, entre -1 et 1 */
        public double getTranslationX() {
            return translationX;
        }

        /** @return intensité des images rémanentes de l'Archer */
        public double getAfterimage() {
            return afterimage;
        }

        /** @return intensité du symbole sacré du Paladin */
        public double getSymboleSacre() {
            return symboleSacre;
        }

        /** @return préparation visuelle : incantation, tension d'arc ou charge */
        public double getPreparation() {
            return preparation;
        }

        /** @return intensité de la frappe, du slash ou de l'impact de marteau */
        public double getFrappe() {
            return frappe;
        }

        /** @return étincelles métalliques du Guerrier pendant l'attaque */
        public double getEtincellesAttaque() {
            return etincellesAttaque;
        }

        /** @return progression du projectile entre 0 et 1, ou 0 s'il n'existe pas */
        public double getProjectile() {
            return projectile;
        }

        /** @return {@code true} tant que le projectile est en vol */
        public boolean isProjectileActif() {
            return projectileActif;
        }

        /** @return intensité de l'impact lumineux synchronisé avec les dégâts */
        public double getExplosion() {
            return explosion;
        }
    }

    /**
     * Instantané de l'animation d'attente d'un combattant.
     *
     * <p>Chaque valeur est normalisée et strictement graphique : elle ne
     * modifie ni le modèle, ni la position logique du sprite, ni le tour de
     * jeu. Quand l'état est suspendu, toutes les composantes sont mises à zéro
     * mais le temps propre du combattant est conservé pour une reprise sans
     * saut visuel.</p>
     */
    public static final class EtatIdle {

        private final boolean actif;
        private final long temps;
        private final double respiration;
        private final double mouvementCorps;
        private final double mouvementArme;
        private final double posture;
        private final StyleAttaque style;

        private EtatIdle(boolean actif, long temps, double respiration,
                         double mouvementCorps, double mouvementArme,
                         double posture, StyleAttaque style) {
            this.actif = actif;
            this.temps = Math.max(0, temps);
            this.respiration = respiration;
            this.mouvementCorps = mouvementCorps;
            this.mouvementArme = mouvementArme;
            this.posture = posture;
            this.style = style;
        }

        static EtatIdle repos(boolean actif, StyleAttaque style) {
            return new EtatIdle(actif, 0, 0, 0, 0, 0, style);
        }

        /**
         * Calcule une oscillation douce à partir de l'horloge propre du
         * combattant. Le joueur et l'adversaire utilisent des périodes et des
         * phases différentes afin que leurs attitudes ne se synchronisent pas.
         */
        static EtatIdle calculer(long temps, boolean actif, StyleAttaque style,
                                 boolean adversaire) {
            long t = Math.max(0, temps);
            if (!actif) {
                return new EtatIdle(false, t, 0, 0, 0, 0, style);
            }
            double cycle = Math.PI * 2;
            double respiration;
            double mouvementCorps;
            double mouvementArme;
            double posture;
            if (adversaire) {
                respiration = Math.sin(cycle * t / 2100.0 + 0.8);
                mouvementCorps = Math.sin(cycle * t / 2500.0 + 1.6);
                mouvementArme = Math.sin(cycle * t / 1750.0 + 2.4);
                posture = Math.sin(cycle * t / 2900.0 + 0.4);
            } else {
                respiration = Math.sin(cycle * t / 1850.0);
                mouvementCorps = Math.sin(cycle * t / 2300.0 + 0.6);
                mouvementArme = Math.sin(cycle * t / 1600.0 + 1.3);
                posture = Math.sin(cycle * t / 2750.0 + 0.2);
            }
            return new EtatIdle(true, t, respiration, mouvementCorps,
                    mouvementArme, posture, style);
        }

        /** @return {@code true} quand l'animation d'attente n'est pas suspendue */
        public boolean isActif() {
            return actif;
        }

        /** @return temps propre écoulé, même pendant une suspension */
        public long getTemps() {
            return temps;
        }

        /** @return oscillation verticale de la respiration, entre -1 et 1 */
        public double getRespiration() {
            return respiration;
        }

        /** @return léger balancement du corps, entre -1 et 1 */
        public double getMouvementCorps() {
            return mouvementCorps;
        }

        /** @return oscillation de l'arme ou de l'élément magique */
        public double getMouvementArme() {
            return mouvementArme;
        }

        /** @return variation discrète de la posture */
        public double getPosture() {
            return posture;
        }

        /** @return style visuel déduit de la classe réelle, ou {@code null} */
        public StyleAttaque getStyle() {
            return style;
        }
    }

    /** Construit l'écran de combat à partir d'un contrôleur déjà initialisé. */
    public CombatPanel(ControleurCombat controleur) {
        super(new BorderLayout(0, 0));
        if (controleur == null) {
            throw new IllegalArgumentException("Le controleur de combat est obligatoire.");
        }
        this.controleur = controleur;
        setBackground(Theme.FOND);
        // Fond Fantasy HD de l'écran de combat, chargé depuis resources/images.
        this.fond = Theme.chargerImage("background_forest.png");
        scene = new SceneCombattants();

        panneauJoueur = new PanneauCombattant("VOTRE CHAMPION");
        panneauAdversaire = new PanneauCombattant("ADVERSAIRE");
        valeurTour = new JLabel();
        message = Theme.creerStatut("A vous de jouer.");
        message.setBorder(BorderFactory.createEmptyBorder(2, 12, 2, 12));
        resultat = new JLabel();
        // Trois lignes suffisent : le journal reste défilable et la scène garde
        // de la hauteur pour les personnages, même à la taille minimale.
        journal = new JTextArea(3, 30) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Color selection = getSelectionColor();
                setSelectionColor(new Color(0, 0, 0, 0));
                super.paintComponent(graphics);
                setSelectionColor(selection);
            }
        };

        boutonAttaquer = Theme.creerBouton("Attaquer");
        boutonDefendre = Theme.creerBouton("Défendre");
        boutonCompetence = Theme.creerBouton("Compétence spéciale");
        boutonSoigner = Theme.creerBouton("Se soigner");
        boutonRetour = Theme.creerBouton("Retour au menu");

        construireInterface();
        mettreAJour(controleur.getApercu());
        initialiserIdle();
        // La vue s'inscrit auprès du contrôleur : chaque action mettra à jour
        // les PV, les ressources, le journal et les boutons automatiquement.
        controleur.setObservateur(this);
    }

    /** @param listener contrôleur de navigation, ou {@code null} */
    public void setRetourListener(RetourListener listener) {
        this.listener = listener;
    }

    /** @return contrôleur utilisé par cette vue (utile pour les tests d'interface) */
    public ControleurCombat getControleur() {
        return controleur;
    }

    /** @return tour courant affiché */
    public String getTour() {
        return valeurTour.getText();
    }

    /** @return message d'action affiché */
    public String getMessage() {
        return message.getText();
    }

    /** @return résultat affiché, ou chaîne vide */
    public String getResultat() {
        return resultat.getText();
    }

    /** @return contenu complet du journal de combat */
    public String getJournal() {
        return journal.getText();
    }

    /** @return position du curseur dans le journal (utile pour les tests) */
    public int getPositionCurseurJournal() {
        return journal.getCaretPosition();
    }

    /** @return {@code true} si du texte est sélectionné dans le journal */
    public boolean isJournalSelectionne() {
        return journal.getSelectionStart() != journal.getSelectionEnd();
    }

    /** @return nom du champion affiché */
    public String getNomJoueur() {
        return panneauJoueur.nom.getText();
    }

    /** @return classe du champion affichée */
    public String getClasseJoueur() {
        return panneauJoueur.classe.getText();
    }

    /** @return points de vie affichés du champion */
    public String getPointsVieJoueur() {
        return panneauJoueur.pv.getText();
    }

    /** @return ressource affichée du champion */
    public String getRessourceJoueur() {
        return panneauJoueur.ressource.getText();
    }

    /** @return compétence signature affichée (nom, mana et cooldown) */
    public String getCompetenceJoueur() {
        return panneauJoueur.competence.getText();
    }

    /** @return nom de l'adversaire affiché */
    public String getNomAdversaire() {
        return panneauAdversaire.nom.getText();
    }

    /** @return classe de l'adversaire affichée */
    public String getClasseAdversaire() {
        return panneauAdversaire.classe.getText();
    }

    /** @return points de vie affichés de l'adversaire */
    public String getPointsVieAdversaire() {
        return panneauAdversaire.pv.getText();
    }

    /** @return ressource affichée de l'adversaire */
    public String getRessourceAdversaire() {
        return panneauAdversaire.ressource.getText();
    }

    /** @return {@code true} si les deux sprites Fantasy HD sont chargés */
    public boolean isPortraitPresent() {
        return scene.aDeuxSprites();
    }

    /** @return bouton Attaquer (utile pour les tests d'interface) */
    public JButton getBoutonAttaquer() {
        return boutonAttaquer;
    }

    /** @return bouton Défendre (utile pour les tests d'interface) */
    public JButton getBoutonDefendre() {
        return boutonDefendre;
    }

    /** @return bouton Compétence spéciale (utile pour les tests d'interface) */
    public JButton getBoutonCompetence() {
        return boutonCompetence;
    }

    /** @return bouton Se soigner (utile pour les tests d'interface) */
    public JButton getBoutonSoigner() {
        return boutonSoigner;
    }

    /** @return bouton Retour au menu (utile pour les tests d'interface) */
    public JButton getBoutonRetour() {
        return boutonRetour;
    }

    private void construireInterface() {
        // HUD compact en haut : les PV/Mana restent lisibles, les grandes cartes
        // ne contiennent plus les personnages (ceux-ci sont peints dans la scène).
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(construireTitre(), BorderLayout.NORTH);
        JPanel hud = new JPanel(new GridLayout(1, 2, 24, 0));
        hud.setOpaque(false);
        hud.setBorder(BorderFactory.createEmptyBorder(2, 30, 6, 30));
        hud.add(panneauJoueur);
        hud.add(panneauAdversaire);
        haut.add(hud, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        add(scene, BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createEmptyBorder(2, 24, 6, 24));

        JPanel zoneActions = new JPanel(new BorderLayout());
        zoneActions.setOpaque(false);
        zoneActions.add(message, BorderLayout.NORTH);
        zoneActions.add(construireActions(), BorderLayout.SOUTH);
        bas.add(zoneActions, BorderLayout.NORTH);

        JPanel journalCadre = new JPanel(new BorderLayout(4, 4));
        journalCadre.setOpaque(false);
        journalCadre.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JLabel titreJournal = new JLabel("JOURNAL DE COMBAT");
        titreJournal.setFont(Theme.PETIT);
        titreJournal.setForeground(Theme.OR);
        journalCadre.add(titreJournal, BorderLayout.NORTH);

        journal.setFont(Theme.PETIT);
        journal.setBackground(new Color(10, 10, 15));
        journal.setForeground(Theme.TEXTE);
        journal.setEditable(false);
        // Aucune sélection bleue persistante : le curseur est déplacé en fin de
        // texte sans sélection, tout en gardant le copier/coller disponible.
        journal.setSelectionColor(new Color(0, 0, 0, 0));
        journal.setSelectedTextColor(Theme.TEXTE);
        journal.setCaretColor(Theme.OR_CLAIR);
        journal.setLineWrap(true);
        journal.setWrapStyleWord(true);
        defilementJournal = new JScrollPane(journal);
        Theme.styliserDefilement(defilementJournal);
        defilementJournal.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        journalCadre.add(defilementJournal, BorderLayout.CENTER);

        resultat.setFont(Theme.SOUS_TITRE);
        resultat.setForeground(Theme.OR_CLAIR);
        resultat.setHorizontalAlignment(SwingConstants.CENTER);
        journalCadre.add(resultat, BorderLayout.SOUTH);
        bas.add(journalCadre, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    private JPanel construireTitre() {
        JPanel titre = new JPanel(new BorderLayout());
        titre.setOpaque(false);
        titre.setBorder(BorderFactory.createEmptyBorder(8, 20, 0, 20));
        JLabel grandTitre = new JLabel("COMBAT", SwingConstants.CENTER);
        grandTitre.setFont(Theme.TITRE_FANTASY.deriveFont(24f));
        grandTitre.setForeground(Theme.OR);
        titre.add(grandTitre, BorderLayout.NORTH);

        valeurTour.setFont(Theme.SOUS_TITRE);
        valeurTour.setForeground(Theme.OR_CLAIR);
        valeurTour.setHorizontalAlignment(SwingConstants.CENTER);
        titre.add(valeurTour, BorderLayout.SOUTH);
        return titre;
    }

    private JPanel construireActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        configurerBouton(boutonAttaquer, ActionCombat.ATTAQUER, new Dimension(130, 38));
        configurerBouton(boutonDefendre, ActionCombat.DEFENDRE, new Dimension(130, 38));
        configurerBouton(boutonCompetence, ActionCombat.COMPETENCE_SPECIALE, new Dimension(180, 38));
        configurerBouton(boutonSoigner, ActionCombat.SOIGNER, new Dimension(130, 38));

        boutonRetour.setPreferredSize(new Dimension(150, 38));
        boutonRetour.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                annulerAnimation();
                if (listener != null) {
                    listener.retourDemandee();
                }
            }
        });

        actions.add(boutonAttaquer);
        actions.add(boutonDefendre);
        actions.add(boutonCompetence);
        actions.add(boutonSoigner);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(boutonRetour);
        return actions;
    }

    private void configurerBouton(JButton bouton, final ActionCombat action, Dimension taille) {
        bouton.setPreferredSize(taille);
        bouton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evenement) {
                if (action == ActionCombat.ATTAQUER) {
                    demanderAttaque();
                } else if (action == ActionCombat.DEFENDRE) {
                    demanderDefense();
                } else {
                    // Compétence signature ou soin : la phase joueur est animée
                    // avant que le moteur n'applique l'action à l'impact.
                    demanderActionSpecialJoueur(action);
                }
            }
        });
    }

    /**
     * Déclenche l'animation d'attaque. Le calcul des dégâts n'a pas lieu ici :
     * il sera exécuté par le contrôleur une seule fois, à l'instant de l'impact.
     */
    private void demanderAttaque() {
        if (animationEnCours) {
            return;
        }
        if (!controleur.estTourJoueur() || controleur.getCombat().estTermine()) {
            controleur.jouer(ActionCombat.ATTAQUER);
            return;
        }
        if (!isShowing()) {
            // Hors écran affiché (tests unitaires, aperçus) : comportement
            // synchrone historique, sans animation.
            controleur.jouer(ActionCombat.ATTAQUER);
            return;
        }

        animationEnCours = true;
        impactEffectue = false;
        impactEnnemiEffectue = false;
        apercuAdversaireEnAttente = null;
        actionAdversaireAnimee = null;
        animationAdversaireSeule = false;
        combattantActif = CoteAnimation.JOUEUR;
        suspendreIdle(CoteAnimation.JOUEUR);
        styleSpecial = StyleSpecial.AUCUN;
        styleAttaqueAdversaire = null;
        styleDefenseAdversaire = null;
        actionAnimee = ActionCombat.ATTAQUER;
        styleDefense = null;
        // Paladin est testé avant Guerrier dans pourPersonnage().
        styleAttaque = StyleAttaque.pourPersonnage(controleur.getJoueur());
        debutAnimation = System.currentTimeMillis();
        barresDepart[0] = panneauJoueur.barrePv.getValue();
        barresDepart[1] = panneauJoueur.barreRessource.getValue();
        barresDepart[2] = panneauAdversaire.barrePv.getValue();
        barresDepart[3] = panneauAdversaire.barreRessource.getValue();
        System.arraycopy(barresDepart, 0, barresCible, 0, barresDepart.length);
        etatAnimation = EtatAnimation.attaque(styleAttaque, true, false,
                new ParametresAttaque());
        verrouillerBoutons();
        scene.reinitialiserAnimation();
        avancerIdle(0);

        demarrerHorlogeAnimation();
    }

    /**
     * Déclenche l'animation de défense. L'action métier n'a pas lieu ici : le
     * contrôleur sera appelé une seule fois, à l'instant de la garde, sans
     * toucher à la durée réelle de {@code enDefense} définie par le modèle.
     */
    private void demanderDefense() {
        if (animationEnCours) {
            return;
        }
        if (!controleur.estTourJoueur() || controleur.getCombat().estTermine()) {
            controleur.jouer(ActionCombat.DEFENDRE);
            return;
        }
        if (!isShowing()) {
            // Comportement synchrone historique hors écran affiché (tests).
            controleur.jouer(ActionCombat.DEFENDRE);
            return;
        }

        animationEnCours = true;
        impactEffectue = false;
        impactEnnemiEffectue = false;
        apercuAdversaireEnAttente = null;
        actionAdversaireAnimee = null;
        animationAdversaireSeule = false;
        combattantActif = CoteAnimation.JOUEUR;
        suspendreIdle(CoteAnimation.JOUEUR);
        styleSpecial = StyleSpecial.AUCUN;
        styleAttaqueAdversaire = null;
        styleDefenseAdversaire = null;
        actionAnimee = ActionCombat.DEFENDRE;
        styleDefense = StyleDefense.pourPersonnage(controleur.getJoueur());
        styleAttaque = null;
        debutAnimation = System.currentTimeMillis();
        barresDepart[0] = panneauJoueur.barrePv.getValue();
        barresDepart[1] = panneauJoueur.barreRessource.getValue();
        barresDepart[2] = panneauAdversaire.barrePv.getValue();
        barresDepart[3] = panneauAdversaire.barreRessource.getValue();
        System.arraycopy(barresDepart, 0, barresCible, 0, barresDepart.length);
        etatAnimation = EtatAnimation.defense(styleDefense, true, false,
                new ParametresDefense());
        verrouillerBoutons();
        scene.reinitialiserAnimation();
        avancerIdle(0);

        demarrerHorlogeAnimation();
    }

    /**
     * Déclenche l'animation dédiée à la compétence signature ou au soin du
     * joueur. Contrairement à l'ancien chemin synchrone, le moteur n'est appelé
     * qu'à {@link #INSTANT_IMPACT} : préparation, projectile et impact sont donc
     * réellement visibles avant que PV, ressources et journal ne changent.
     */
    private void demanderActionSpecialJoueur(ActionCombat action) {
        if (animationEnCours) {
            return;
        }
        if (!isShowing() || !controleur.peutJouer(action)) {
            // Comportement synchrone historique, notamment hors écran affiché
            // ou pour une action devenue indisponible entre deux clics.
            controleur.jouer(action);
            return;
        }

        Competence competence = controleur.getCompetencePourAction(action);
        StyleSpecial style = StyleSpecial.pour(controleur.getJoueur(), competence);
        String nomCompetence = competence == null ? null : competence.getNom();

        animationEnCours = true;
        impactEffectue = false;
        impactEnnemiEffectue = false;
        apercuAdversaireEnAttente = null;
        actionAdversaireAnimee = null;
        animationAdversaireSeule = false;
        animationSpecialJoueur = true;
        combattantActif = CoteAnimation.JOUEUR;
        suspendreIdle(CoteAnimation.JOUEUR);

        styleSpecial = StyleSpecial.AUCUN;
        styleSpecialJoueur = style;
        competenceSpecialJoueur = competence;
        nomCompetenceJoueur = nomCompetence;
        styleAttaqueAdversaire = null;
        styleDefenseAdversaire = null;
        actionAnimee = action;
        styleDefense = null;
        styleAttaque = null;
        debutAnimation = System.currentTimeMillis();
        barresDepart[0] = panneauJoueur.barrePv.getValue();
        barresDepart[1] = panneauJoueur.barreRessource.getValue();
        barresDepart[2] = panneauAdversaire.barrePv.getValue();
        barresDepart[3] = panneauAdversaire.barreRessource.getValue();
        System.arraycopy(barresDepart, 0, barresCible, 0, barresDepart.length);
        etatAnimation = EtatAnimation.specialJoueur(action, style, nomCompetence,
                new ParametresSpecialJoueur(), false);
        verrouillerBoutons();
        scene.reinitialiserAnimation();
        scene.appliquerSpecialJoueur(style, new ParametresSpecialJoueur());
        avancerIdle(0);

        demarrerHorlogeAnimation();
    }

    /** Désactive toutes les actions et la navigation pendant le mouvement. */
    private void verrouillerBoutons() {
        boutonAttaquer.setEnabled(false);
        boutonDefendre.setEnabled(false);
        boutonCompetence.setEnabled(false);
        boutonSoigner.setEnabled(false);
        boutonRetour.setEnabled(false);
    }

    /** Initialise les styles d'attente à partir des classes réelles. */
    private void initialiserIdle() {
        styleIdleJoueur = StyleAttaque.pourPersonnage(controleur.getJoueur());
        styleIdleAdversaire = StyleAttaque.pourPersonnage(controleur.getAdversaire());
        idleJoueur = EtatIdle.repos(true, styleIdleJoueur);
        idleAdversaire = EtatIdle.repos(true, styleIdleAdversaire);
        scene.appliquerIdle(idleJoueur, idleAdversaire);
        actualiserIdleEtat();
    }

    /**
     * Crée l'unique {@link Timer} Swing de la vue, ou le relance s'il existe.
     * Une seule horloge pilote désormais les actions et les deux animations
     * d'attente ; aucune boucle ni aucun {@code Thread.sleep()} n'est utilisé.
     */
    private void demarrerHorlogeAnimation() {
        if (timerAnimation == null) {
            timerAnimation = new Timer(16, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent evenement) {
                    long maintenant = System.currentTimeMillis();
                    long delta = dernierTickAnimation < 0 ? 16
                            : Math.max(0, Math.min(80, maintenant - dernierTickAnimation));
                    dernierTickAnimation = maintenant;
                    avancerIdle(delta);
                    if (animationEnCours) {
                        avancerAnimation(maintenant - debutAnimation);
                    }
                }
            });
            timerAnimation.setRepeats(true);
        }
        if (!timerAnimation.isRunning()) {
            dernierTickAnimation = System.currentTimeMillis();
            timerAnimation.start();
        }
    }

    /**
     * Avance les deux animations d'attente d'un delta donné. Le temps de chaque
     * combattant n'augmente que lorsqu'il n'est pas suspendu, ce qui garantit
     * une reprise sans saut après son action.
     *
     * @param millis millisecondes écoulées depuis la dernière image
     */
    public void avancerIdle(long millis) {
        long delta = Math.max(0, millis);
        if (!idleJoueurSuspendu) {
            tempsIdleJoueur += delta;
        }
        if (!idleAdversaireSuspendu) {
            tempsIdleAdversaire += delta;
        }
        actualiserIdleEtat();
    }

    /**
     * Recalcule les deux instantanés d'attente depuis leur horloge propre et
     * leur drapeau de suspension, puis les publie dans l'état observable.
     * Un changement de rôle pendant une action est ainsi immédiatement visible,
     * sans attendre le prochain delta de l'horloge.
     */
    private void actualiserIdleEtat() {
        idleJoueur = EtatIdle.calculer(tempsIdleJoueur, !idleJoueurSuspendu,
                styleIdleJoueur, false);
        idleAdversaire = EtatIdle.calculer(tempsIdleAdversaire, !idleAdversaireSuspendu,
                styleIdleAdversaire, true);
        scene.appliquerIdle(idleJoueur, idleAdversaire);
        if (etatAnimation != null) {
            etatAnimation = etatAnimation.avecIdle(idleJoueur, idleAdversaire);
        }
    }

    /** Suspend uniquement le personnage qui commence son action. */
    private void suspendreIdle(CoteAnimation cote) {
        idleJoueurSuspendu = cote == CoteAnimation.JOUEUR;
        idleAdversaireSuspendu = cote == CoteAnimation.ADVERSAIRE;
        actualiserIdleEtat();
    }

    /** Le joueur reprend son attente dès que l'adversaire entre en scène. */
    private void basculerIdleVersAdversaire() {
        idleJoueurSuspendu = false;
        idleAdversaireSuspendu = true;
        actualiserIdleEtat();
    }

    /**
     * Avance la séquence visuelle à une date donnée.
     *
     * <p>Cette méthode est appelée par le {@link Timer} et peut aussi être
     * pilotée directement par les tests afin de rendre chaque étape
     * déterministe, sans attendre l'horloge réelle.</p>
     *
     * @param millis millisecondes écoulées depuis le début de l'animation
     */
    public void avancerAnimation(long millis) {
        if (!animationEnCours) {
            return;
        }
        int duree = dureeAnimationCourante();
        long temps = Math.max(0, Math.min(duree, millis));
        if (animationSpecialJoueur) {
            avancerSpecialJoueur(temps, duree);
        } else if (animationAdversaireSeule) {
            avancerActionImmediate(temps, duree);
        } else if (actionAnimee == ActionCombat.DEFENDRE) {
            avancerDefense(temps, duree);
        } else {
            avancerAttaque(temps, duree);
        }
        actualiserIdleEtat();
        // Seule la scène est repeinte à chaque frame : le fond et le HUD
        // n'ont pas changé, ce qui évite d'accumuler des repaints coûteux.
    }

    /**
     * Anime une compétence ou un soin immédiat : seule la réponse de l'IA
     * possède une séquence visuelle, l'action du joueur restant synchrone.
     */
    private void avancerActionImmediate(long temps, int duree) {
        if (temps >= DEBUT_ANIMATION_ENNEMI) {
            // La compétence/le soin du joueur est déjà terminé : son attente
            // reprend tandis que l'adversaire entre à son tour en action.
            combattantActif = CoteAnimation.ADVERSAIRE;
            basculerIdleVersAdversaire();
        }
        ParametresEnnemi ennemi = calculerParametresEnnemi(temps);
        appliquerReponseAdverse(temps, ennemi,
                EtatAnimation.repos(actionAnimee, null, null), 0);
        if (temps >= duree) {
            finaliserAnimation();
        }
    }

    /**
     * Avance la séquence dédiée à la compétence jouée par le joueur. Les effets
     * graphiques précèdent l'appel métier unique, puis la réponse de l'IA
     * reprend exactement le même calendrier que pour une attaque normale.
     */
    private void avancerSpecialJoueur(long temps, int duree) {
        if (!impactEffectue && temps >= INSTANT_IMPACT) {
            impactEffectue = true;
            // Unique appel métier de la compétence ou du soin : le moteur
            // applique dégâts, coûts, journal et réponse adverse en une fois.
            controleur.jouer(actionAnimee);
        }

        ParametresSpecialJoueur parametres = calculerParametresSpecialJoueur(temps);
        double proportionBarres = 0;
        if (impactEffectue) {
            proportionBarres = temps < INSTANT_IMPACT ? 0
                    : Math.min(1, (double) (temps - INSTANT_IMPACT)
                            / (DEBUT_ANIMATION_ENNEMI - INSTANT_IMPACT));
            interpolerBarres(proportionBarres);
        }

        EtatAnimation base = EtatAnimation.specialJoueur(actionAnimee,
                styleSpecialJoueur, nomCompetenceJoueur, parametres, impactEffectue);
        scene.appliquerSpecialJoueur(styleSpecialJoueur, parametres);
        ParametresEnnemi ennemi = calculerParametresEnnemi(temps);
        if (temps >= DEBUT_ANIMATION_ENNEMI) {
            combattantActif = CoteAnimation.ADVERSAIRE;
            basculerIdleVersAdversaire();
            appliquerReponseAdverse(temps, ennemi, base, proportionBarres);
        } else {
            etatAnimation = base;
            scene.appliquerEnnemi(ennemi, null, null, StyleSpecial.AUCUN);
        }
        if (temps >= duree) {
            finaliserAnimation();
        }
    }

    /**
     * Produit les paramètres purement graphiques de la compétence joueur.
     * Aucun résultat de combat n'est consulté : seules des progressions entre
     * 0 et 1 sont calculées, à partir du style déduit de la vraie compétence.
     */
    private ParametresSpecialJoueur calculerParametresSpecialJoueur(long temps) {
        ParametresSpecialJoueur p = new ParametresSpecialJoueur();
        long t = Math.max(0, temps);

        if (t < INSTANT_IMPACT) {
            double charge = easing(progression(t, 60, 330));
            p.preparation(charge).aura(0.30 * charge);
            switch (styleSpecialJoueur) {
                case COUP_PUISSANT:
                    p.avancee(0.92 * easing(progression(t, 40, FIN_AVANCEE)));
                    break;
                case BOULE_DE_FEU:
                    p.aura(easing(progression(t, 100, 300)));
                    if (t >= 260) {
                        p.projectile(progression(t, 260, INSTANT_IMPACT))
                                .projectileActif(true);
                    }
                    break;
                case TIR_MULTIPLE:
                    p.aura(0.18 * charge);
                    if (t >= 250) {
                        p.projectile(progression(t, 250, INSTANT_IMPACT))
                                .projectileActif(true);
                    }
                    break;
                case SOIN_SACRE:
                    p.aura(easing(progression(t, 80, INSTANT_IMPACT)));
                    break;
                default:
                    break;
            }
            return p;
        }

        double contact = 1 - easing(progression(t, INSTANT_IMPACT, FIN_IMPACT));
        if (styleSpecialJoueur == StyleSpecial.SOIN_SACRE) {
            return p.soin(contact).aura(Math.max(0.35, contact));
        }

        p.frappe(contact).explosion(contact)
                .reculAdversaire(contact).flashAdversaire(contact)
                .clignotementAdversaire(t < FIN_IMPACT
                        && ((t - INSTANT_IMPACT) / 70) % 2 == 0);
        if (styleSpecialJoueur == StyleSpecial.COUP_PUISSANT) {
            p.avancee(1 - 0.55 * easing(progression(t, INSTANT_IMPACT, FIN_IMPACT)));
        } else if (styleSpecialJoueur == StyleSpecial.BOULE_DE_FEU
                || styleSpecialJoueur == StyleSpecial.TIR_MULTIPLE) {
            p.projectile(1).projectileActif(t < FIN_IMPACT);
        }
        return p;
    }

    /**
     * Avance la séquence d'attaque. Le style change le dessin, jamais l'instant
     * métier : le contrôleur est appelé une seule fois à {@link #INSTANT_IMPACT},
     * exactement quand l'effet visuel d'impact devient visible.
     */
    private void avancerAttaque(long temps, int duree) {
        if (!impactEffectue && temps >= INSTANT_IMPACT) {
            impactEffectue = true;
            // Unique appel métier de l'attaque : une seule évaluation des
            // dégâts, du tour de l'IA, du résultat et de l'historique.
            controleur.jouer(ActionCombat.ATTAQUER);
        }

        StyleAttaque style = styleAttaque == null ? StyleAttaque.GUERRIER : styleAttaque;
        ParametresAttaque parametres = style.calculer(temps);
        double proportionBarres = 0;

        if (impactEffectue) {
            proportionBarres = temps < INSTANT_IMPACT ? 0
                    : Math.min(1, (double) (temps - INSTANT_IMPACT)
                            / (FIN_IMPACT - INSTANT_IMPACT));
            interpolerBarres(proportionBarres);
        }

        EtatAnimation base = EtatAnimation.attaque(style, true, impactEffectue, parametres);
        scene.appliquerAnimation(style, parametres);
        ParametresEnnemi ennemi = calculerParametresEnnemi(temps);
        if (temps >= DEBUT_ANIMATION_ENNEMI) {
            combattantActif = CoteAnimation.ADVERSAIRE;
            basculerIdleVersAdversaire();
            appliquerReponseAdverse(temps, ennemi, base, proportionBarres);
        } else {
            etatAnimation = base;
            scene.appliquerEnnemi(ennemi, null, null, StyleSpecial.AUCUN);
        }
        if (temps >= duree) {
            finaliserAnimation();
        }
    }

    /**
     * Avance la séquence de défense. Le style varie selon la classe, mais
     * l'instant métier et la durée restent communs à toutes les classes.
     * Les paramètres visuels sont purement graphiques : leur disparition ne
     * retire jamais le bonus {@code enDefense} du modèle, qui reste consommé
     * uniquement par une attaque reçue.
     */
    private void avancerDefense(long temps, int duree) {
        if (!impactEffectue && temps >= INSTANT_GARDE_DEFENSE) {
            impactEffectue = true;
            // Unique appel métier de la défense : seDefendre() puis, le cas
            // échéant, la réponse de l'IA, exactement comme sans animation.
            controleur.jouer(ActionCombat.DEFENDRE);
        }

        StyleDefense style = styleDefense == null ? StyleDefense.GUERRIER : styleDefense;
        ParametresDefense parametres = style.calculer(temps);
        double proportionBarres = 0;

        if (impactEffectue) {
            proportionBarres = temps < INSTANT_GARDE_DEFENSE ? 0
                    : Math.min(1, (double) (temps - INSTANT_GARDE_DEFENSE)
                            / (FIN_AURA_DEFENSE - INSTANT_GARDE_DEFENSE));
            interpolerBarres(proportionBarres);
        }

        EtatAnimation base = EtatAnimation.defense(style, true, impactEffectue, parametres);
        scene.appliquerDefense(style, parametres);
        ParametresEnnemi ennemi = calculerParametresEnnemi(temps);
        if (temps >= DEBUT_ANIMATION_ENNEMI) {
            combattantActif = CoteAnimation.ADVERSAIRE;
            basculerIdleVersAdversaire();
            appliquerReponseAdverse(temps, ennemi, base, proportionBarres);
        } else {
            etatAnimation = base;
            scene.appliquerEnnemi(ennemi, null, null, StyleSpecial.AUCUN);
        }
        if (temps >= duree) {
            finaliserAnimation();
        }
    }

    /**
     * Calcule les paramètres visuels de la réponse adverse à partir de
     * l'action réellement choisie par l'IA. Aucune valeur n'est recalculée :
     * seules des progressions entre 0 et 1 sont produites ici.
     */
    private ParametresEnnemi calculerParametresEnnemi(long temps) {
        ParametresEnnemi parametres = new ParametresEnnemi();
        if (temps < DEBUT_ANIMATION_ENNEMI || actionAdversaireAnimee == null) {
            return parametres;
        }
        long t = temps - DEBUT_ANIMATION_ENNEMI;
        double avance = easing(progression(t, 0, FIN_AVANCEE_ENNEMI));
        double preparation = easing(progression(t, 0, INSTANT_IMPACT_ENNEMI));
        double frappe = 1 - progression(t, INSTANT_IMPACT_ENNEMI, FIN_IMPACT_ENNEMI);
        double lumiere = 1 - progression(t, INSTANT_IMPACT_ENNEMI, FIN_IMPACT_ENNEMI);
        boolean soin = actionAdversaireAnimee == ActionCombat.SOIGNER
                || styleSpecial == StyleSpecial.SOIN_SACRE;
        boolean defense = actionAdversaireAnimee == ActionCombat.DEFENDRE;
        boolean attaque = !soin && !defense;
        parametres.preparation(preparation);

        if (defense) {
            parametres.garde(preparation)
                    .aura(preparation)
                    .particules(t >= INSTANT_IMPACT_ENNEMI);
        }
        if (soin) {
            parametres.aura(preparation)
                    .soin(lumiere)
                    .particules(t >= 0);
        }
        if (attaque) {
            parametres.avancee(avance);
            boolean projectile = styleSpecial == StyleSpecial.BOULE_DE_FEU
                    || styleSpecial == StyleSpecial.TIR_MULTIPLE
                    || styleAttaqueAdversaire == StyleAttaque.MAGE
                    || styleAttaqueAdversaire == StyleAttaque.ARCHER;
            if (projectile && t < INSTANT_IMPACT_ENNEMI) {
                parametres.projectileActif(true)
                        .projectile(progression(t, FIN_AVANCEE_ENNEMI, INSTANT_IMPACT_ENNEMI));
            }
            if (t >= INSTANT_IMPACT_ENNEMI) {
                parametres.frappe(frappe).explosion(lumiere)
                        .reculeJoueur(frappe).flashJoueur(lumiere)
                        .clignotementJoueur(t < FIN_IMPACT_ENNEMI);
            }
        }
        return parametres;
    }

    /**
     * Applique la réponse de l'IA sur la scène et publie son résultat exactement
     * à l'impact visuel. Le calcul a déjà été fait par le moteur avant cette
     * méthode : elle ne fait que révéler l'aperçu mis en attente.
     */
    private void appliquerReponseAdverse(long temps, ParametresEnnemi parametres,
                                         EtatAnimation etatJoueur,
                                         double proportionBarres) {
        long t = temps - DEBUT_ANIMATION_ENNEMI;
        if (!impactEnnemiEffectue && t >= INSTANT_IMPACT_ENNEMI
                && apercuAdversaireEnAttente != null) {
            impactEnnemiEffectue = true;
            int[] affiches = {
                panneauJoueur.barrePv.getValue(),
                panneauJoueur.barreRessource.getValue(),
                panneauAdversaire.barrePv.getValue(),
                panneauAdversaire.barreRessource.getValue()
            };
            ApercuCombat apercu = apercuAdversaireEnAttente;
            apercuAdversaireEnAttente = null;
            appliquerApercu(apercu, false);
            System.arraycopy(affiches, 0, barresDepart, 0, barresDepart.length);
            interpolerBarres(proportionBarres);
        }
        scene.appliquerEnnemi(parametres, styleAttaqueAdversaire,
                styleDefenseAdversaire, styleSpecial);
        etatAnimation = etatJoueur.avecReponse(actionAdversaireAnimee, styleSpecial,
                styleAttaqueAdversaire, styleDefenseAdversaire, parametres,
                impactEnnemiEffectue);
    }

    private int dureeAnimationCourante() {
        return actionAnimee == ActionCombat.DEFENDRE
                ? DUREE_ANIMATION_DEFENSE : DUREE_ANIMATION;
    }

    /** @return progression linéaire bornée entre deux instants de la séquence */
    private static double progression(long temps, int debut, int fin) {
        if (fin <= debut) {
            return 1;
        }
        return Math.max(0, Math.min(1, (double) (temps - debut) / (fin - debut)));
    }

    private static double easing(double valeur) {
        double v = Math.max(0, Math.min(1, valeur));
        return v * v * (3 - 2 * v);
    }

    private void interpolerBarres(double proportion) {
        panneauJoueur.fixerValeursBarres(
                valeurInterpolee(barresDepart[0], barresCible[0], proportion),
                valeurInterpolee(barresDepart[1], barresCible[1], proportion));
        panneauAdversaire.fixerValeursBarres(
                valeurInterpolee(barresDepart[2], barresCible[2], proportion),
                valeurInterpolee(barresDepart[3], barresCible[3], proportion));
    }

    private static int valeurInterpolee(int depart, int cible, double proportion) {
        return (int) Math.round(depart + (cible - depart) * proportion);
    }

    /** Termine immédiatement une animation en cours, action métier comprise. */
    public void terminerAnimation() {
        if (!animationEnCours) {
            return;
        }
        int duree = dureeAnimationCourante();
        if (!impactEffectue) {
            impactEffectue = true;
            controleur.jouer(actionAnimee);
        }
        avancerAnimation(duree);
    }

    /** Interrompt une animation sans appliquer l'action (navigation, fermeture). */
    private void annulerAnimation() {
        if (!animationEnCours) {
            return;
        }
        // Le Timer reste le même : il revient simplement à l'attente après une
        // navigation, sans créer de second Timer concurrent.
        if (apercuAdversaireEnAttente != null) {
            // Une fermeture en pleine réponse IA ne doit pas masquer un résultat
            // déjà calculé : on révèle l'état réel avant de quitter l'animation.
            appliquerApercu(apercuAdversaireEnAttente, false);
            apercuAdversaireEnAttente = null;
        }
        animationEnCours = false;
        impactEffectue = false;
        impactEnnemiEffectue = false;
        actionAnimee = null;
        actionAdversaireAnimee = null;
        animationAdversaireSeule = false;
        animationSpecialJoueur = false;
        combattantActif = CoteAnimation.AUCUN;
        styleSpecial = StyleSpecial.AUCUN;
        styleSpecialJoueur = StyleSpecial.AUCUN;
        competenceSpecialJoueur = null;
        nomCompetenceJoueur = null;
        styleAttaqueAdversaire = null;
        styleDefenseAdversaire = null;
        styleDefense = null;
        styleAttaque = null;
        idleJoueurSuspendu = false;
        idleAdversaireSuspendu = false;
        etatAnimation = EtatAnimation.repos();
        scene.reinitialiserAnimation();
        avancerIdle(0);
        if (dernierApercu != null) {
            appliquerEtatBoutons(dernierApercu);
        }
        repaint();
    }

    private void finaliserAnimation() {
        // Le Timer n'est pas arrêté : la même horloge bascule immédiatement sur
        // l'animation d'attente des deux personnages.
        if (apercuAdversaireEnAttente != null) {
            appliquerApercu(apercuAdversaireEnAttente, false);
            apercuAdversaireEnAttente = null;
        }
        animationEnCours = false;
        animationSpecialJoueur = false;
        combattantActif = CoteAnimation.AUCUN;
        idleJoueurSuspendu = false;
        idleAdversaireSuspendu = false;
        styleSpecialJoueur = StyleSpecial.AUCUN;
        competenceSpecialJoueur = null;
        nomCompetenceJoueur = null;
        etatAnimation = EtatAnimation.repos(actionAnimee, styleDefense, styleAttaque);
        scene.reinitialiserAnimation();
        avancerIdle(0);
        interpolerBarres(1);
        if (controleur.getApercu() != null) {
            dernierApercu = controleur.getApercu();
        }
        if (dernierApercu != null) {
            appliquerEtatBoutons(dernierApercu);
        }
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        // L'attente commence dès que la scène est affichée, avant toute action.
        demarrerHorlogeAnimation();
    }

    @Override
    public void removeNotify() {
        // Seule la sortie de l'écran arrête l'unique horloge Swing.
        if (timerAnimation != null) {
            timerAnimation.stop();
            timerAnimation = null;
        }
        dernierTickAnimation = -1;
        annulerAnimation();
        super.removeNotify();
    }

    /** @return instantané courant de l'animation d'attaque ou de défense */
    public EtatAnimation getEtatAnimation() {
        return etatAnimation;
    }

    /** @return {@code true} pendant une animation d'attaque ou de défense */
    public boolean isAnimationEnCours() {
        return animationEnCours;
    }

    /** @return {@code true} pendant l'animation dédiée à une compétence joueur */
    public boolean isAnimationSpecialJoueur() {
        return animationSpecialJoueur;
    }

    @Override
    public void combatModifie(ApercuCombat apercu) {
        // L'action du joueur est publiée au moment de l'impact. Quand une
        // compétence est animée, l'aperçu apporte la vérité métier : on s'en
        // sert pour stabiliser le nom et le style affichés, sans recalculer la
        // compétence et sans toucher au calendrier de l'attaque normale.
        if (animationEnCours && animationSpecialJoueur
                && apercu.getPhase() == ApercuCombat.PhaseCombat.JOUEUR) {
            ActionCombat actionReelle = apercu.getActionJoueur();
            if (actionReelle != null) {
                actionAnimee = actionReelle;
            }
            if (actionReelle == ActionCombat.COMPETENCE_SPECIALE) {
                Competence competenceReelle = apercu.getCompetenceJoueur();
                if (competenceReelle != null) {
                    styleSpecialJoueur = StyleSpecial.pour(
                            controleur.getJoueur(), competenceReelle);
                    competenceSpecialJoueur = competenceReelle;
                    nomCompetenceJoueur = competenceReelle.getNom();
                }
            }
            mettreAJour(apercu);
            return;
        }
        // L'action de l'IA est déjà calculée par le moteur, mais sa publication
        // est retenue jusqu'à l'impact visuel : PV et journal ne doivent jamais
        // changer avant que le coup adverse n'atteigne le joueur.
        if (animationEnCours && apercu.getPhase() == ApercuCombat.PhaseCombat.ADVERSAIRE) {
            apercuAdversaireEnAttente = apercu;
            actionAdversaireAnimee = apercu.getActionAdversaire();
            Competence speciale = apercu.getCompetenceAdversaire();
            styleSpecial = StyleSpecial.pour(controleur.getAdversaire(), speciale);
            styleAttaqueAdversaire = StyleAttaque.pourPersonnage(controleur.getAdversaire());
            styleDefenseAdversaire = StyleDefense.pourPersonnage(controleur.getAdversaire());
            // Le résultat est connu immédiatement même si les PV et le journal
            // n'apparaissent qu'à l'impact : le banner final reste synchrone.
            mettreAJourResultat(apercu);
            verrouillerBoutons();
            return;
        }
        mettreAJour(apercu);
    }

    private void mettreAJour(ApercuCombat apercu) {
        appliquerApercu(apercu, true);
    }

    private void appliquerApercu(ApercuCombat apercu, boolean animerBarres) {
        dernierApercu = apercu;
        panneauJoueur.mettreAJour(apercu.getJoueur());
        panneauAdversaire.mettreAJour(apercu.getAdversaire());
        // Les barres rejoignent progressivement les valeurs réelles produites
        // par le moteur ; l'aperçu en attente fournit la seconde moitié du
        // mouvement au moment de l'impact adverse.
        barresCible[0] = apercu.getJoueur().getPourcentageVie();
        barresCible[1] = apercu.getJoueur().getPourcentageRessource();
        barresCible[2] = apercu.getAdversaire().getPourcentageVie();
        barresCible[3] = apercu.getAdversaire().getPourcentageRessource();
        if (animerBarres) {
            interpolerBarres(0);
        }
        // Le sprite du joueur suit sa classe réelle ; l'adversaire n'a pas de
        // sprite dédié par classe, donc enemy.png est utilisé pour tous les cas.
        scene.mettreAJour(Theme.imagePersonnage(apercu.getJoueur().getClasse()),
                Theme.imageAdversaire());
        valeurTour.setText(apercu.getTour());
        message.setText(apercu.getMessage());

        StringBuilder texte = new StringBuilder();
        for (String ligne : apercu.getJournal()) {
            texte.append(ligne).append('\n');
        }
        String ancienTexte = journal.getText();
        if (!ancienTexte.equals(texte.toString())) {
            journal.setText(texte.toString());
        }
        int fin = journal.getDocument().getLength();
        // Aucune sélection : le caret se place simplement à la fin, puis le
        // viewport amène la dernière ligne visible.
        journal.setCaretPosition(fin);
        try {
            java.awt.Rectangle derniereLigne = journal.modelToView(fin);
            if (derniereLigne != null) {
                journal.scrollRectToVisible(derniereLigne);
            }
        } catch (javax.swing.text.BadLocationException e) {
            // Le document vient d'être remplacé : le caret seul suffit.
        }

        mettreAJourResultat(apercu);

        if (animationEnCours) {
            verrouillerBoutons();
        } else {
            appliquerEtatBoutons(apercu);
        }
    }

    /** Affiche le banner final dès que le moteur a décidé du résultat. */
    private void mettreAJourResultat(ApercuCombat apercu) {
        if (apercu.isTerminee()) {
            String issue = apercu.isVictoire() ? "Victoire" : "Défaite";
            resultat.setText(issue
                    + " — " + apercu.getResultat().getVainqueur().getNom()
                    + " l'emporte en " + apercu.getResultat().getNombreTours() + " tours");
        } else {
            resultat.setText("");
        }
    }

    /** Restaure les boutons exactement selon l'état réel du combat. */
    private void appliquerEtatBoutons(ApercuCombat apercu) {
        boolean actif = apercu.isActionsActives();
        boutonAttaquer.setEnabled(actif);
        boutonDefendre.setEnabled(actif);
        boutonCompetence.setEnabled(actif && apercu.isSpecialDisponible());
        String competence = apercu.getJoueur().getCompetence();
        boutonCompetence.setToolTipText(apercu.isSpecialDisponible()
                ? "Utiliser " + competence
                : "Indisponible : " + competence);
        boutonSoigner.setVisible(apercu.isSoinPropose());
        boutonSoigner.setEnabled(actif && apercu.isSoinDisponible());
        boutonSoigner.setToolTipText(apercu.isSoinDisponible()
                ? "Rendre des points de vie"
                : "PV pleins ou ressources insuffisantes");
        boutonRetour.setEnabled(true);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Le fond et les sprites sont déjà mis à l'échelle dans des caches :
        // une interpolation légère suffit pour rester fluide à chaque frame.
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        dessinerFond(g);
        g.setStroke(Theme.traitDore());
        g.setColor(new Color(Theme.OR.getRed(), Theme.OR.getGreen(), Theme.OR.getBlue(), 150));
        g.drawRect(14, 14, getWidth() - 29, getHeight() - 29);
        g.dispose();
    }

    /**
     * Dessine l'arrière-plan en mode couverture : le facteur d'échelle est le
     * plus grand des deux rapports, donc l'image n'est jamais déformée et
     * l'excédent est simplement recadré de façon symétrique.
     *
     * @param g contexte graphique déjà créé par {@link #paintComponent(Graphics)}
     */
    private void dessinerFond(Graphics2D g) {
        int largeur = getWidth();
        int hauteur = getHeight();
        if (fond == null || largeur <= 0 || hauteur <= 0) {
            g.setColor(Theme.FOND);
            g.fillRect(0, 0, largeur, hauteur);
            return;
        }
        if (fondEchelle == null || largeur != largeurFondCache || hauteur != hauteurFondCache) {
            double echelle = Math.max((double) largeur / fond.getWidth(),
                    (double) hauteur / fond.getHeight());
            int largeurImage = (int) Math.ceil(fond.getWidth() * echelle);
            int hauteurImage = (int) Math.ceil(fond.getHeight() * echelle);
            BufferedImage image = new BufferedImage(largeurImage, hauteurImage,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D copie = image.createGraphics();
            copie.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            copie.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            copie.drawImage(fond, 0, 0, largeurImage, hauteurImage, this);
            copie.dispose();
            fondEchelle = image;
            largeurFondCache = largeur;
            hauteurFondCache = hauteur;
            decalageFondX = (largeur - largeurImage) / 2;
            decalageFondY = (hauteur - hauteurImage) / 2;
        }
        g.drawImage(fondEchelle, decalageFondX, decalageFondY, this);
        // Voile léger : la forêt reste visible derrière les panneaux et le texte.
        g.setPaint(new GradientPaint(0, 0, new Color(5, 5, 10, 100),
                0, hauteur, new Color(3, 3, 7, 170)));
        g.fillRect(0, 0, largeur, hauteur);
    }

    /**
     * Scène centrale transparente : les deux sprites HD sont dessinés en pied,
     * l'un à gauche, l'autre à droite, sans carte opaque autour d'eux.
     *
     * <p>Le facteur d'échelle est le plus petit des deux rapports disponibles :
     * l'image est donc toujours contenue dans sa zone sans jamais être
     * déformée. Le dessin est recalculé à chaque peinture, ce qui suit les
     * redimensionnements de la fenêtre.</p>
     */
    private static class SceneCombattants extends JPanel {

        private static final long serialVersionUID = 1L;

        private BufferedImage spriteJoueur;
        private BufferedImage spriteAdversaire;
        private String cheminJoueur;
        private String cheminAdversaire;

        // Versions mises à l'échelle, reconstruites uniquement quand la
        // taille de la scène ou le sprite source change.
        private BufferedImage spriteJoueurEchelle;
        private BufferedImage spriteAdversaireEchelle;
        private BufferedImage sourceJoueurCache;
        private BufferedImage sourceAdversaireCache;
        private int zoneCache = -1;
        private int hauteurUtileCache = -1;

        private double avanceeJoueur;
        private double balancierJoueur;
        private double reculAdversaire;
        private double intensiteFlash;
        private boolean clignotementAdversaire;

        // Paramètres propres à la défense : ils ne modifient jamais l'état
        // métier du personnage, seulement sa représentation à l'écran.
        private StyleDefense styleDefense;
        private double reculeJoueur;
        private double gardeJoueur;
        private double intensiteAura;
        private boolean particulesDefense;
        private double blocageDefense;
        private double etincellesDefense;
        private double cercleMagique;
        private double translationDefense;
        private double afterimageDefense;
        private double symboleSacre;

        // Paramètres propres à l'attaque : ils ne calculent jamais de dégâts.
        private StyleAttaque styleAttaque;
        private double preparationAttaque;
        private double frappeAttaque;
        private double etincellesAttaque;
        private double projectileAttaque;
        private boolean projectileActif;
        private double explosionAttaque;

        // Paramètres de la réponse adverse : ils sont strictement visuels et
        // ne modifient ni les dégâts, ni les PV, ni la ressource du modèle.
        private StyleAttaque styleAttaqueEnnemi;
        private StyleDefense styleDefenseEnnemi;
        private StyleSpecial styleSpecialEnnemi;
        private double avanceeEnnemi;
        private double preparationEnnemi;
        private double frappeEnnemi;
        private double projectileEnnemi;
        private boolean projectileEnnemiActif;
        private double explosionEnnemi;
        private double gardeEnnemi;
        private double auraEnnemi;
        private boolean particulesEnnemi;
        private double soinEnnemi;
        private double reculeJoueurImpact;
        private double flashJoueur;
        private boolean clignotementJoueur;

        // Paramètres de la compétence signature jouée par le joueur. Ils sont
        // distincts de ceux de l'attaque normale pour ne jamais modifier son
        // calendrier ni ses effets, même quand les deux séquences se succèdent.
        private StyleSpecial styleSpecialJoueur = StyleSpecial.AUCUN;
        private double avanceeSpecialJoueur;
        private double preparationSpecialJoueur;
        private double frappeSpecialJoueur;
        private double projectileSpecialJoueur;
        private boolean projectileSpecialJoueurActif;
        private double explosionSpecialJoueur;
        private double soinSpecialJoueur;
        private double auraSpecialJoueur;
        private double reculAdversaireSpecial;
        private double flashAdversaireSpecial;
        private boolean clignotementAdversaireSpecial;

        // Attentes permanentes : deux états distincts, jamais modifiés par les
        // valeurs de dégâts, de PV ou de ressources du modèle.
        private EtatIdle idleJoueur = EtatIdle.repos(true, null);
        private EtatIdle idleAdversaire = EtatIdle.repos(true, null);
        private double respirationIdleJoueur;
        private double mouvementCorpsIdleJoueur;
        private double mouvementArmeIdleJoueur;
        private double respirationIdleAdversaire;
        private double mouvementCorpsIdleAdversaire;
        private double mouvementArmeIdleAdversaire;

        SceneCombattants() {
            setOpaque(false);
        }

        boolean aDeuxSprites() {
            return spriteJoueur != null && spriteAdversaire != null;
        }

        /** Charge les sprites uniquement quand le chemin change. */
        void mettreAJour(String cheminJoueur, String cheminAdversaire) {
            if (!egale(this.cheminJoueur, cheminJoueur)) {
                this.cheminJoueur = cheminJoueur;
                this.spriteJoueur = Theme.chargerImage(cheminJoueur);
            }
            if (!egale(this.cheminAdversaire, cheminAdversaire)) {
                this.cheminAdversaire = cheminAdversaire;
                this.spriteAdversaire = Theme.chargerImage(cheminAdversaire);
            }
            repaint();
        }

        /** Reçoit les paramètres visuels calculés par le style d'attaque actif. */
        void appliquerAnimation(StyleAttaque style, ParametresAttaque parametres) {
            this.styleAttaque = style;
            this.avanceeJoueur = parametres.avancee;
            this.balancierJoueur = parametres.balancier;
            this.reculAdversaire = parametres.recul;
            this.intensiteFlash = parametres.flash;
            this.clignotementAdversaire = parametres.clignotement;
            this.preparationAttaque = parametres.preparation;
            this.frappeAttaque = parametres.frappe;
            this.etincellesAttaque = parametres.etincelles;
            this.projectileAttaque = parametres.projectile;
            this.projectileActif = parametres.projectileActif;
            this.explosionAttaque = parametres.explosion;
            repaint();
        }

        /** Reçoit les paramètres visuels calculés par le style de défense actif. */
        void appliquerDefense(StyleDefense style, ParametresDefense parametres) {
            this.styleDefense = style;
            this.reculeJoueur = parametres.reculeJoueur;
            this.gardeJoueur = parametres.gardeJoueur;
            this.intensiteAura = parametres.aura;
            this.particulesDefense = parametres.particules;
            this.blocageDefense = parametres.blocage;
            this.etincellesDefense = parametres.etincelles;
            this.cercleMagique = parametres.cercleMagique;
            this.translationDefense = parametres.translationX;
            this.afterimageDefense = parametres.afterimage;
            this.symboleSacre = parametres.symboleSacre;
            repaint();
        }

        /** Reçoit les paramètres visuels de la réponse réellement jouée par l'IA. */
        void appliquerEnnemi(ParametresEnnemi parametres, StyleAttaque styleAttaque,
                             StyleDefense styleDefense, StyleSpecial styleSpecial) {
            this.styleAttaqueEnnemi = styleAttaque;
            this.styleDefenseEnnemi = styleDefense;
            this.styleSpecialEnnemi = styleSpecial == null ? StyleSpecial.AUCUN : styleSpecial;
            this.avanceeEnnemi = parametres.avancee;
            this.preparationEnnemi = parametres.preparation;
            this.frappeEnnemi = parametres.frappe;
            this.projectileEnnemi = parametres.projectile;
            this.projectileEnnemiActif = parametres.projectileActif;
            this.explosionEnnemi = parametres.explosion;
            this.gardeEnnemi = parametres.garde;
            this.auraEnnemi = parametres.aura;
            this.particulesEnnemi = parametres.particules;
            this.soinEnnemi = parametres.soin;
            this.reculeJoueurImpact = parametres.reculeJoueur;
            this.flashJoueur = parametres.flashJoueur;
            this.clignotementJoueur = parametres.clignotementJoueur;
            repaint();
        }

        /** Reçoit les paramètres visuels de la compétence réelle du joueur. */
        void appliquerSpecialJoueur(StyleSpecial style, ParametresSpecialJoueur parametres) {
            this.styleSpecialJoueur = style == null ? StyleSpecial.AUCUN : style;
            this.avanceeSpecialJoueur = parametres.avancee;
            this.preparationSpecialJoueur = parametres.preparation;
            this.frappeSpecialJoueur = parametres.frappe;
            this.projectileSpecialJoueur = parametres.projectile;
            this.projectileSpecialJoueurActif = parametres.projectileActif;
            this.explosionSpecialJoueur = parametres.explosion;
            this.soinSpecialJoueur = parametres.soin;
            this.auraSpecialJoueur = parametres.aura;
            this.reculAdversaireSpecial = parametres.reculAdversaire;
            this.flashAdversaireSpecial = parametres.flashAdversaire;
            this.clignotementAdversaireSpecial = parametres.clignotementAdversaire;
            repaint();
        }

        /** Reçoit les deux états d'attente calculés par l'horloge commune. */
        void appliquerIdle(EtatIdle joueur, EtatIdle adversaire) {
            this.idleJoueur = joueur == null ? EtatIdle.repos(true, null) : joueur;
            this.idleAdversaire = adversaire == null ? EtatIdle.repos(true, null) : adversaire;
            this.respirationIdleJoueur = this.idleJoueur.getRespiration();
            this.mouvementCorpsIdleJoueur = this.idleJoueur.getMouvementCorps();
            this.mouvementArmeIdleJoueur = this.idleJoueur.getMouvementArme();
            this.respirationIdleAdversaire = this.idleAdversaire.getRespiration();
            this.mouvementCorpsIdleAdversaire = this.idleAdversaire.getMouvementCorps();
            this.mouvementArmeIdleAdversaire = this.idleAdversaire.getMouvementArme();
            repaint();
        }

        /** Ramène la scène à son état de repos, sans toucher au modèle. */
        void reinitialiserAnimation() {
            avanceeJoueur = 0;
            balancierJoueur = 0;
            reculAdversaire = 0;
            intensiteFlash = 0;
            clignotementAdversaire = false;
            styleDefense = null;
            reculeJoueur = 0;
            gardeJoueur = 0;
            intensiteAura = 0;
            particulesDefense = false;
            blocageDefense = 0;
            etincellesDefense = 0;
            cercleMagique = 0;
            translationDefense = 0;
            afterimageDefense = 0;
            symboleSacre = 0;
            styleAttaque = null;
            preparationAttaque = 0;
            frappeAttaque = 0;
            etincellesAttaque = 0;
            projectileAttaque = 0;
            projectileActif = false;
            explosionAttaque = 0;
            styleAttaqueEnnemi = null;
            styleDefenseEnnemi = null;
            styleSpecialEnnemi = StyleSpecial.AUCUN;
            avanceeEnnemi = 0;
            preparationEnnemi = 0;
            frappeEnnemi = 0;
            projectileEnnemi = 0;
            projectileEnnemiActif = false;
            explosionEnnemi = 0;
            gardeEnnemi = 0;
            auraEnnemi = 0;
            particulesEnnemi = false;
            soinEnnemi = 0;
            reculeJoueurImpact = 0;
            flashJoueur = 0;
            clignotementJoueur = false;
            styleSpecialJoueur = StyleSpecial.AUCUN;
            avanceeSpecialJoueur = 0;
            preparationSpecialJoueur = 0;
            frappeSpecialJoueur = 0;
            projectileSpecialJoueur = 0;
            projectileSpecialJoueurActif = false;
            explosionSpecialJoueur = 0;
            soinSpecialJoueur = 0;
            auraSpecialJoueur = 0;
            reculAdversaireSpecial = 0;
            flashAdversaireSpecial = 0;
            clignotementAdversaireSpecial = false;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Les sprites sont redimensionnés une fois dans redimensionner() ;
            // ici l'interpolation ne sert que pour la rotation de l'attaque.
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            int largeur = getWidth();
            int hauteur = getHeight();
            if (largeur > 0 && hauteur > 0) {
                int marge = Math.max(10, Math.min(36, largeur / 30));
                int espaceCentral = Math.max(56, (int) (largeur * 0.10));
                int zone = Math.max(1, (largeur - 2 * marge - espaceCentral) / 2);
                int hauteurUtile = Math.max(1, hauteur - 24);
                if (zone != zoneCache || hauteurUtile != hauteurUtileCache
                        || spriteJoueur != sourceJoueurCache
                        || spriteAdversaire != sourceAdversaireCache) {
                    spriteJoueurEchelle = redimensionner(spriteJoueur, zone, hauteurUtile);
                    spriteAdversaireEchelle = redimensionner(spriteAdversaire, zone, hauteurUtile);
                    sourceJoueurCache = spriteJoueur;
                    sourceAdversaireCache = spriteAdversaire;
                    zoneCache = zone;
                    hauteurUtileCache = hauteurUtile;
                }

                int deplacementJoueur = (int) Math.round(
                        (avanceeJoueur + avanceeSpecialJoueur
                                - reculeJoueur - reculeJoueurImpact) * zone * 0.55
                                + translationDefense * zone * 0.42);
                int debutJoueur = marge + deplacementJoueur;
                int debutAdversaire = largeur - marge - zone
                        - (int) Math.round(avanceeEnnemi * zone * 0.45)
                        + (int) Math.round((reculAdversaire
                                + reculAdversaireSpecial) * zone * 0.12);
                int centreJoueurX = debutJoueur + zone / 2;
                int centreJoueurY = hauteur / 2;
                int respirationJoueurPx = (int) Math.round(
                        idleJoueur.getRespiration() * 3 + idleJoueur.getPosture());
                int respirationAdversairePx = (int) Math.round(
                        idleAdversaire.getRespiration() * 3
                                + idleAdversaire.getPosture() * 0.7);
                if (spriteJoueurEchelle != null) {
                    // Avancée/balancier pour l'attaque, recule/garde/esquive
                    // pour la défense, recul d'impact pour la riposte adverse.
                    int largeurJoueur = spriteJoueurEchelle.getWidth();
                    int hauteurJoueur = spriteJoueurEchelle.getHeight();
                    double rotationJoueur = balancierJoueur * 14.0 - gardeJoueur * 16.0
                            - reculeJoueurImpact * 12.0 + frappeSpecialJoueur * 12.0;
                    if (afterimageDefense > 0) {
                        int decalage = (int) Math.round(zone * 0.20 * afterimageDefense);
                        dessinerSpectre(g, spriteJoueurEchelle,
                                debutJoueur - decalage, zone, hauteur,
                                0.32 * afterimageDefense);
                        dessinerSpectre(g, spriteJoueurEchelle,
                                debutJoueur - decalage / 2, zone, hauteur,
                                0.18 * afterimageDefense);
                    }
                    dessinerSprite(g, spriteJoueurEchelle, debutJoueur,
                            zone, hauteur, rotationJoueur, 1.0, respirationJoueurPx);
                    if (idleJoueur.isActif() && idleJoueur.getStyle() != null) {
                        dessinerArmeIdle(g, debutJoueur, zone, hauteur,
                                largeurJoueur, hauteurJoueur, idleJoueur,
                                false, respirationJoueurPx);
                    }
                    if (styleAttaque != null && (preparationAttaque > 0
                            || frappeAttaque > 0 || etincellesAttaque > 0)) {
                        dessinerEffetsAttaqueJoueur(g, debutJoueur, zone, hauteur,
                                largeurJoueur, hauteurJoueur);
                    }
                    if (intensiteAura > 0 || cercleMagique > 0 || symboleSacre > 0
                            || blocageDefense > 0 || etincellesDefense > 0
                            || afterimageDefense > 0) {
                        dessinerEffetsDefense(g, debutJoueur, zone, hauteur,
                                largeurJoueur, hauteurJoueur);
                    }
                    if (styleSpecialJoueur != StyleSpecial.AUCUN) {
                        dessinerEffetsSpecialJoueur(g, debutJoueur, zone, hauteur,
                                largeurJoueur, hauteurJoueur);
                    }
                    if (soinSpecialJoueur > 0) {
                        dessinerSoinJoueur(g, debutJoueur, zone, hauteur,
                                largeurJoueur, hauteurJoueur);
                    }
                }
                int centreCibleX = debutAdversaire + zone / 4;
                int centreCibleY = hauteur / 2;
                if (spriteAdversaireEchelle != null) {
                    double opacite = (clignotementAdversaire
                            || clignotementAdversaireSpecial) ? 0.35 : 1.0;
                    double rotationAdversaire = -balancierJoueur * 5.0
                            + preparationEnnemi * 13.0 - frappeEnnemi * 18.0
                            - flashAdversaireSpecial * 8.0;
                    dessinerSprite(g, spriteAdversaireEchelle, debutAdversaire,
                            zone, hauteur, rotationAdversaire, opacite,
                            respirationAdversairePx);
                    if (idleAdversaire.isActif() && idleAdversaire.getStyle() != null) {
                        dessinerArmeIdle(g, debutAdversaire, zone, hauteur,
                                spriteAdversaireEchelle.getWidth(),
                                spriteAdversaireEchelle.getHeight(), idleAdversaire,
                                true, respirationAdversairePx);
                    }
                    if (auraEnnemi > 0 || gardeEnnemi > 0 || soinEnnemi > 0
                            || preparationEnnemi > 0 || frappeEnnemi > 0) {
                        dessinerEffetsEnnemi(g, debutAdversaire, zone, hauteur,
                                spriteAdversaireEchelle.getWidth(),
                                spriteAdversaireEchelle.getHeight());
                    }
                }
                if (projectileActif && spriteJoueurEchelle != null) {
                    dessinerProjectile(g, debutJoueur, zone, hauteur,
                            centreCibleX, centreCibleY);
                }
                if (projectileEnnemiActif && spriteJoueurEchelle != null) {
                    dessinerProjectileEnnemi(g, debutAdversaire, zone, hauteur,
                            centreJoueurX, centreJoueurY);
                }
                if (projectileSpecialJoueurActif && spriteJoueurEchelle != null) {
                    dessinerProjectileSpecialJoueur(g, debutJoueur, zone, hauteur,
                            centreCibleX, centreCibleY);
                }
                if (flashAdversaireSpecial > 0 && spriteAdversaireEchelle != null) {
                    int largeurAdversaire = spriteAdversaireEchelle.getWidth();
                    int hauteurAdversaire = spriteAdversaireEchelle.getHeight();
                    int contactAdversaireX = debutAdversaire
                            + (zone - largeurAdversaire) / 2;
                    int contactAdversaireY = hauteur - 12 - hauteurAdversaire
                            + (int) (hauteurAdversaire * 0.42);
                    dessinerImpactSpecialJoueur(g, contactAdversaireX,
                            contactAdversaireY, largeurAdversaire, hauteurAdversaire);
                }
                if (intensiteFlash > 0) {
                    // L'impact apparaît au contact, sur le bord gauche de
                    // l'adversaire, plutôt qu'au centre abstrait de la scène.
                    if (styleAttaque == null || styleAttaque == StyleAttaque.GUERRIER) {
                        dessinerImpact(g, centreCibleX, centreCibleY);
                    } else {
                        dessinerImpactAttaque(g, centreCibleX, centreCibleY);
                    }
                }
                if (flashJoueur > 0 && spriteJoueurEchelle != null) {
                    int largeurJoueur = spriteJoueurEchelle.getWidth();
                    int hauteurJoueur = spriteJoueurEchelle.getHeight();
                    int contactJoueurX = debutJoueur + largeurJoueur
                            + (zone - largeurJoueur) / 2;
                    int contactJoueurY = hauteur - 12 - hauteurJoueur
                            + (int) (hauteurJoueur * 0.42);
                    dessinerImpactEnnemi(g, contactJoueurX, contactJoueurY);
                }
                if (clignotementJoueur && spriteJoueurEchelle != null) {
                    // Voile bref sur le sprite du joueur, sans altérer l'image source.
                    Graphics2D copie = (Graphics2D) g.create();
                    copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                            0.22f));
                    copie.setColor(new Color(255, 90, 80));
                    copie.fillRect(debutJoueur, 0, zone, hauteur);
                    copie.dispose();
                }
                dessinerVs(g, largeur, hauteur);
            }
            g.dispose();
        }

        /** Redimensionne un sprite HD une seule fois pour une zone donnée. */
        private static BufferedImage redimensionner(BufferedImage source,
                                                    int zone, int hauteurUtile) {
            if (source == null) {
                return null;
            }
            double echelle = Math.min((double) zone / source.getWidth(),
                    (double) hauteurUtile / source.getHeight());
            int largeur = Math.max(1, (int) Math.round(source.getWidth() * echelle));
            int hauteur = Math.max(1, (int) Math.round(source.getHeight() * echelle));
            BufferedImage cible = new BufferedImage(largeur, hauteur,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D copie = cible.createGraphics();
            copie.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            copie.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            copie.drawImage(source, 0, 0, largeur, hauteur, null);
            copie.dispose();
            return cible;
        }

        private void dessinerSprite(Graphics2D g, BufferedImage sprite, int debutZone,
                                    int zone, int hauteur, double rotation, double opacite,
                                    int decalageVertical) {
            int largeurImage = sprite.getWidth();
            int hauteurImage = sprite.getHeight();
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage - decalageVertical;

            // L'ombre reste au sol : la rotation du sprite s'applique autour
            // de ses pieds, ce qui donne une impulsion naturelle de l'arme.
            int ombreLargeur = (int) (largeurImage * 0.62);
            int ombreHauteur = Math.max(4, hauteurImage / 26);
            g.setColor(new Color(0, 0, 0, 90));
            g.fillOval(x + (largeurImage - ombreLargeur) / 2,
                    hauteur - 12 - ombreHauteur / 2, ombreLargeur, ombreHauteur);

            Graphics2D copie = (Graphics2D) g.create();
            if (opacite < 1) {
                copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        (float) Math.max(0, Math.min(1, opacite))));
            }
            if (rotation != 0) {
                double pivotX = x + largeurImage / 2.0;
                double pivotY = y + hauteurImage;
                copie.translate(pivotX, pivotY);
                copie.rotate(Math.toRadians(rotation));
                copie.translate(-pivotX, -pivotY);
            }
            copie.drawImage(sprite, x, y, largeurImage, hauteurImage, this);
            copie.dispose();
        }

        /**
         * Détail d'arme ou d'élément magique qui accompagne la respiration.
         * Le trait reste très transparent : il suggère le mouvement sans
         * couvrir le sprite ni modifier l'image source.
         */
        private void dessinerArmeIdle(Graphics2D g, int debutZone, int zone, int hauteur,
                                      int largeurImage, int hauteurImage, EtatIdle idle,
                                      boolean adversaire, int decalageVertical) {
            StyleAttaque style = idle.getStyle();
            if (style == null) {
                return;
            }
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage - decalageVertical;
            // Le détail reste à l'extérieur du sprite : il ne recolorie jamais
            // les pixels d'origine et reste sous le seuil alpha des tests.
            int contactX = adversaire ? x - 14 : x + largeurImage + 14;
            int contactY = y + (int) (hauteurImage * 0.40)
                    + (int) Math.round(idle.getMouvementCorps() * 2);
            int oscillation = (int) Math.round(
                    idle.getMouvementArme() * Math.max(3, hauteurImage * 0.03));

            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.20f));
            copie.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(150, 175, 185));
            switch (style) {
                case MAGE:
                    int rayon = 5 + Math.max(0, oscillation / 2);
                    copie.fillOval(contactX - rayon, contactY - rayon + oscillation,
                            2 * rayon, 2 * rayon);
                    break;
                case ARCHER:
                    copie.draw(new Arc2D.Double(contactX - 8, contactY - 20 + oscillation,
                            16, 40, 90, 180, Arc2D.OPEN));
                    copie.drawLine(contactX - 8, contactY + oscillation,
                            contactX + 8, contactY + oscillation);
                    break;
                case PALADIN:
                    copie.drawLine(contactX, contactY + 18 - oscillation,
                            contactX, contactY - 18 + oscillation);
                    copie.fillOval(contactX - 4, contactY - 18 + oscillation, 8, 8);
                    break;
                default:
                    copie.draw(new Arc2D.Double(contactX - 12, contactY - 12 + oscillation,
                            24, 24, 200, 140, Arc2D.OPEN));
                    break;
            }
            copie.dispose();
        }

        /** Image rémanente du sprite, sans ombre, pour l'esquive de l'Archer. */
        private void dessinerSpectre(Graphics2D g, BufferedImage sprite, int debutZone,
                                     int zone, int hauteur, double opacite) {
            int x = debutZone + (zone - sprite.getWidth()) / 2;
            int y = hauteur - 12 - sprite.getHeight();
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) Math.max(0, Math.min(0.5, opacite))));
            copie.drawImage(sprite, x, y, sprite.getWidth(), sprite.getHeight(), this);
            copie.dispose();
        }

        /** Dispatch graphique des effets portés par le sprite du joueur. */
        private void dessinerEffetsAttaqueJoueur(Graphics2D g, int debutZone, int zone,
                                                 int hauteur, int largeurImage,
                                                 int hauteurImage) {
            if (styleAttaque == null) {
                return;
            }
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage;
            switch (styleAttaque) {
                case GUERRIER:
                    dessinerSlashGuerrier(g, x, y, largeurImage, hauteurImage);
                    break;
                case MAGE:
                    dessinerOrbeMage(g, x, y, largeurImage, hauteurImage);
                    break;
                case ARCHER:
                    dessinerArcArcher(g, x, y, largeurImage, hauteurImage);
                    break;
                case PALADIN:
                    dessinerMarteauPaladin(g, x, y, largeurImage, hauteurImage);
                    break;
                default:
                    break;
            }
        }

        /** Dispatch des effets visuels de la compétence réelle du joueur. */
        private void dessinerEffetsSpecialJoueur(Graphics2D g, int debutZone, int zone,
                                                 int hauteur, int largeurImage,
                                                 int hauteurImage) {
            if (styleSpecialJoueur == StyleSpecial.AUCUN) {
                return;
            }
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage;
            switch (styleSpecialJoueur) {
                case COUP_PUISSANT:
                    dessinerChargeGuerrier(g, x, y, largeurImage, hauteurImage);
                    break;
                case BOULE_DE_FEU:
                    dessinerIncantationMage(g, x, y, largeurImage, hauteurImage);
                    break;
                case TIR_MULTIPLE:
                    dessinerTripleArc(g, x, y, largeurImage, hauteurImage);
                    break;
                case SOIN_SACRE:
                    dessinerAuraSacreJoueur(g, x, y, largeurImage, hauteurImage);
                    break;
                default:
                    break;
            }
        }

        /** Guerrier : charge d'épée, arc d'acier élargi et onde de choc. */
        private void dessinerChargeGuerrier(Graphics2D g, int x, int y,
                                            int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationSpecialJoueur, Math.max(frappeSpecialJoueur,
                            explosionSpecialJoueur))));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            int contactX = x + largeur + (int) (largeur * 0.05);
            int contactY = y + (int) (hauteur * 0.42);
            copie.setStroke(new BasicStroke(Math.max(3f, 10f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 246, 205, 245));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.46,
                    contactY - hauteur * 0.40, largeur * 0.92, hauteur * 0.80,
                    -78, 152, Arc2D.OPEN));
            copie.setColor(new Color(255, 178, 70, 240));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.34,
                    contactY - hauteur * 0.28, largeur * 0.68, hauteur * 0.56,
                    118, 118, Arc2D.OPEN));
            if (explosionSpecialJoueur > 0) {
                copie.setStroke(new BasicStroke(Math.max(1f, 3f
                        * (float) explosionSpecialJoueur)));
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6;
                    int interieur = 8 + i % 3 * 5;
                    int exterieur = 30 + i % 4 * 10;
                    copie.setColor(i % 2 == 0
                            ? new Color(255, 255, 232, 250)
                            : new Color(255, 190, 90, 245));
                    copie.drawLine(contactX + (int) Math.round(Math.cos(angle) * interieur),
                            contactY + (int) Math.round(Math.sin(angle) * interieur),
                            contactX + (int) Math.round(Math.cos(angle) * exterieur),
                            contactY + (int) Math.round(Math.sin(angle) * exterieur));
                }
            }
            copie.dispose();
        }

        /** Mage : cercle d'invocation et boule de feu grandissante en main. */
        private void dessinerIncantationMage(Graphics2D g, int x, int y,
                                             int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationSpecialJoueur, auraSpecialJoueur)));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            int centreX = x + largeur / 2;
            int solY = y + hauteur;
            int rayonX = Math.max(18, (int) (largeur * 0.62 * intensite));
            int rayonY = Math.max(6, (int) (hauteur * 0.05 * intensite));
            copie.setStroke(new BasicStroke(Math.max(1f, 3f * (float) intensite)));
            copie.setColor(new Color(255, 150, 70, 235));
            copie.drawOval(centreX - rayonX, solY - rayonY, 2 * rayonX, 2 * rayonY);
            copie.setColor(new Color(255, 226, 130, 235));
            copie.draw(new Arc2D.Double(centreX - rayonX * 0.7,
                    solY - rayonY * 1.6, rayonX * 1.4, rayonY * 3.2,
                    20, 320, Arc2D.OPEN));
            int orbX = x + largeur + (int) (largeur * 0.04);
            int orbY = y + (int) (hauteur * 0.36);
            int rayon = 8 + (int) Math.round(22 * preparationSpecialJoueur);
            copie.setPaint(new GradientPaint(orbX - rayon, orbY - rayon,
                    new Color(255, 246, 190, 250), orbX + rayon, orbY + rayon,
                    new Color(235, 70, 30, 245)));
            copie.fillOval(orbX - rayon, orbY - rayon, 2 * rayon, 2 * rayon);
            copie.setColor(new Color(255, 170, 60, 245));
            copie.drawOval(orbX - rayon - 5, orbY - rayon - 5,
                    2 * rayon + 10, 2 * rayon + 10);
            copie.dispose();
        }

        /** Archer : trois arcs superposés, un par flèche de Tir multiple. */
        private void dessinerTripleArc(Graphics2D g, int x, int y,
                                       int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, preparationSpecialJoueur));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 4f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int arcX = x + largeur + (int) (largeur * 0.05);
            int arcY = y + (int) (hauteur * 0.40);
            int demieHauteur = Math.max(16, (int) (hauteur * 0.26 * intensite));
            int largeurArc = Math.max(10, (int) (largeur * 0.14));
            for (int i = -1; i <= 1; i++) {
                int decalage = i * Math.max(7, demieHauteur / 3);
                copie.setColor(new Color(150, 255, 220, 240));
                copie.draw(new Arc2D.Double(arcX - largeurArc / 2,
                        arcY + decalage - demieHauteur, largeurArc, 2 * demieHauteur,
                        -90, 180, Arc2D.OPEN));
                copie.setColor(new Color(240, 255, 250, 245));
                copie.drawLine(arcX - largeurArc / 3, arcY + decalage,
                        arcX + largeurArc, arcY + decalage);
            }
            copie.dispose();
        }

        /** Paladin : aura dorée et symbole sacré avant le soin de Soin sacré. */
        private void dessinerAuraSacreJoueur(Graphics2D g, int x, int y,
                                             int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(auraSpecialJoueur, soinSpecialJoueur)));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.88 * intensite)));
            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.42);
            int rayonX = Math.max(20, (int) (largeur * 0.66 * intensite));
            int rayonY = Math.max(26, (int) (hauteur * 0.42 * intensite));
            copie.setPaint(new GradientPaint(centreX, centreY - rayonY,
                    new Color(255, 248, 200, 30), centreX, centreY + rayonY,
                    new Color(255, 185, 60, 100)));
            copie.fillOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite)));
            copie.setColor(new Color(255, 216, 120, 240));
            copie.drawOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            copie.setStroke(new BasicStroke(1f));
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                int px = centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.96);
                int py = centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.96);
                copie.setColor(new Color(255, 246, 200, 245));
                copie.fillOval(px - 2, py - 2, 4, 4);
            }
            copie.dispose();
        }

        /** Guerrier : lacération d'acier et étincelles au moment de la frappe. */
        private void dessinerSlashGuerrier(Graphics2D g, int x, int y,
                                           int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationAttaque, Math.max(frappeAttaque,
                            etincellesAttaque))));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int contactX = x + largeur + (int) (largeur * 0.04);
            int contactY = y + (int) (hauteur * 0.42);
            copie.setColor(new Color(255, 250, 222, 245));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.34,
                    contactY - hauteur * 0.32, largeur * 0.68, hauteur * 0.64,
                    -70, 145, Arc2D.OPEN));
            copie.setColor(new Color(255, 214, 130, 235));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.24,
                    contactY - hauteur * 0.22, largeur * 0.48, hauteur * 0.44,
                    115, 115, Arc2D.OPEN));
            if (etincellesAttaque > 0) {
                copie.setStroke(new BasicStroke(Math.max(1f, 2.5f
                        * (float) etincellesAttaque)));
                for (int i = 0; i < 10; i++) {
                    double angle = -1.15 + i * 0.25;
                    int interieur = 6 + i % 3 * 3;
                    int exterieur = 20 + i % 4 * 7;
                    copie.setColor(i % 2 == 0
                            ? new Color(255, 253, 232, 250)
                            : new Color(255, 216, 132, 245));
                    copie.drawLine(contactX + (int) Math.round(Math.cos(angle) * interieur),
                            contactY + (int) Math.round(Math.sin(angle) * interieur),
                            contactX + (int) Math.round(Math.cos(angle) * exterieur),
                            contactY + (int) Math.round(Math.sin(angle) * exterieur));
                }
            }
            copie.dispose();
        }

        /** Mage : boule d'énergie violette tenue en main pendant l'incantation. */
        private void dessinerOrbeMage(Graphics2D g, int x, int y,
                                      int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, preparationAttaque));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));
            int centreX = x + largeur + (int) (largeur * 0.02);
            int centreY = y + (int) (hauteur * 0.36);
            int rayon = 8 + (int) Math.round(18 * intensite);
            copie.setPaint(new GradientPaint(centreX - rayon, centreY - rayon,
                    new Color(245, 215, 255, 245), centreX + rayon, centreY + rayon,
                    new Color(135, 55, 230, 235)));
            copie.fillOval(centreX - rayon, centreY - rayon, 2 * rayon, 2 * rayon);
            copie.setStroke(new BasicStroke(Math.max(1.5f, 4f * (float) intensite)));
            copie.setColor(new Color(205, 125, 255, 240));
            copie.drawOval(centreX - rayon - 5, centreY - rayon - 5,
                    2 * rayon + 10, 2 * rayon + 10);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                int interieur = rayon + 8;
                int exterieur = rayon + 18;
                copie.drawLine(centreX + (int) Math.round(Math.cos(angle) * interieur),
                        centreY + (int) Math.round(Math.sin(angle) * interieur),
                        centreX + (int) Math.round(Math.cos(angle) * exterieur),
                        centreY + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        /** Archer : arc levé, corde tendue et flèche prête à partir. */
        private void dessinerArcArcher(Graphics2D g, int x, int y,
                                       int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, preparationAttaque));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int arcX = x + largeur + (int) (largeur * 0.04);
            int arcY = y + (int) (hauteur * 0.40);
            int demieHauteur = Math.max(18, (int) (hauteur * 0.28 * intensite));
            int largeurArc = Math.max(10, (int) (largeur * 0.14));
            copie.setColor(new Color(150, 255, 220, 235));
            copie.draw(new Arc2D.Double(arcX - largeurArc / 2,
                    arcY - demieHauteur, largeurArc, 2 * demieHauteur,
                    -90, 180, Arc2D.OPEN));
            copie.setColor(new Color(235, 255, 248, 245));
            copie.drawLine(arcX, arcY - demieHauteur,
                    arcX - largeurArc / 3, arcY);
            copie.drawLine(arcX - largeurArc / 3, arcY,
                    arcX, arcY + demieHauteur);
            copie.drawLine(arcX - largeurArc / 3, arcY,
                    arcX + largeurArc, arcY);
            copie.dispose();
        }

        /** Paladin : marteau sacré levé et anneaux de charge dorés. */
        private void dessinerMarteauPaladin(Graphics2D g, int x, int y,
                                            int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationAttaque, frappeAttaque)));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            int centreX = x + largeur / 2;
            int haut = Math.max(8, y - (int) (hauteur * 0.06 * intensite));
            int teteY = haut + (int) (hauteur * 0.05);
            copie.setStroke(new BasicStroke(Math.max(3f, 7f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 232, 160, 240));
            copie.drawLine(centreX, teteY + 14, centreX,
                    y + (int) (hauteur * 0.32));
            int teteLargeur = Math.max(24, (int) (largeur * 0.38 * intensite));
            int teteHauteur = Math.max(16, (int) (hauteur * 0.07 * intensite));
            copie.setColor(new Color(255, 214, 110, 245));
            copie.fillRoundRect(centreX - teteLargeur / 2, teteY - teteHauteur / 2,
                    teteLargeur, teteHauteur, 6, 6);
            copie.setColor(new Color(255, 250, 220, 250));
            copie.draw(new Arc2D.Double(centreX - teteLargeur,
                    teteY - teteHauteur, teteLargeur * 2, teteHauteur * 2,
                    20, 320, Arc2D.OPEN));
            if (preparationAttaque > 0) {
                copie.setStroke(new BasicStroke(2f));
                copie.setColor(new Color(255, 226, 130, 235));
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    int interieur = teteLargeur / 2 + 12;
                    int exterieur = interieur + (int) (18 * intensite);
                    copie.drawLine(
                            centreX + (int) Math.round(Math.cos(angle) * interieur),
                            teteY + (int) Math.round(Math.sin(angle) * interieur),
                            centreX + (int) Math.round(Math.cos(angle) * exterieur),
                            teteY + (int) Math.round(Math.sin(angle) * exterieur));
                }
            }
            copie.dispose();
        }

        /** Projectile visuel du Mage ou flèche de l'Archer, jusqu'à la cible. */
        private void dessinerProjectile(Graphics2D g, int debutZone, int zone,
                                        int hauteur, int cibleX, int cibleY) {
            double progression = Math.max(0, Math.min(1, projectileAttaque));
            int departX = debutZone + (int) (zone * 0.58);
            int departY = hauteur / 2 - (int) (hauteur * 0.12);
            int x = departX + (int) Math.round((cibleX - departX) * progression);
            int y = departY + (int) Math.round((cibleY - departY) * progression
                    - Math.sin(progression * Math.PI) * hauteur * 0.10);

            Graphics2D copie = (Graphics2D) g.create();
            if (styleAttaque == StyleAttaque.MAGE) {
                int rayon = 12;
                copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
                copie.setPaint(new GradientPaint(x - rayon, y - rayon,
                        new Color(248, 220, 255, 250), x + rayon, y + rayon,
                        new Color(150, 60, 235, 245)));
                copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
                copie.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                copie.setColor(new Color(215, 155, 255, 245));
                copie.drawOval(x - rayon - 5, y - rayon - 5,
                        2 * rayon + 10, 2 * rayon + 10);
                copie.setColor(new Color(240, 205, 255, 240));
                for (int i = 0; i < 6; i++) {
                    double angle = i * Math.PI / 3;
                    copie.drawLine(x + (int) Math.round(Math.cos(angle) * rayon),
                            y + (int) Math.round(Math.sin(angle) * rayon),
                            x + (int) Math.round(Math.cos(angle) * (rayon + 12)),
                            y + (int) Math.round(Math.sin(angle) * (rayon + 12)));
                }
            } else if (styleAttaque == StyleAttaque.ARCHER) {
                double angle = Math.atan2(cibleY - departY, cibleX - departX);
                copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
                copie.rotate(angle, x, y);
                copie.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                copie.setColor(new Color(150, 255, 220, 245));
                copie.drawLine(x - 22, y, x + 20, y);
                copie.setStroke(new BasicStroke(2f));
                copie.setColor(new Color(240, 255, 250, 250));
                copie.drawLine(x + 20, y, x + 10, y - 8);
                copie.drawLine(x + 20, y, x + 10, y + 8);
                copie.drawLine(x - 22, y, x - 12, y - 6);
                copie.drawLine(x - 22, y, x - 12, y + 6);
            }
            copie.dispose();
        }

        /** Impact coloré propre au style, affiché au même instant que les dégâts. */
        private void dessinerImpactAttaque(Graphics2D g, int x, int y) {
            double intensite = Math.max(0, Math.min(1, explosionAttaque));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int rayon = 12 + (int) Math.round(65 * intensite);
            if (styleAttaque == StyleAttaque.MAGE) {
                copie.setPaint(new GradientPaint(x, y - rayon,
                        new Color(250, 220, 255, 55), x, y + rayon,
                        new Color(145, 50, 230, 150)));
                copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
                copie.setColor(new Color(205, 125, 255, 245));
                copie.draw(new Arc2D.Double(x - rayon, y - rayon,
                        2 * rayon, 2 * rayon, 25, 310, Arc2D.OPEN));
                copie.setColor(new Color(240, 205, 255, 250));
            } else if (styleAttaque == StyleAttaque.ARCHER) {
                copie.setColor(new Color(150, 255, 220, 245));
                copie.draw(new Arc2D.Double(x - rayon, y - rayon,
                        2 * rayon, 2 * rayon, -60, 240, Arc2D.OPEN));
                copie.setColor(new Color(240, 255, 250, 250));
            } else {
                copie.setPaint(new GradientPaint(x, y - rayon,
                        new Color(255, 250, 210, 60), x, y + rayon,
                        new Color(255, 185, 60, 155)));
                copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
                copie.setColor(new Color(255, 216, 120, 250));
                copie.draw(new Arc2D.Double(x - rayon, y - rayon,
                        2 * rayon, 2 * rayon, 15, 330, Arc2D.OPEN));
                copie.setColor(new Color(255, 250, 220, 250));
            }
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                int interieur = rayon / 2;
                int exterieur = rayon + 12;
                copie.drawLine(x + (int) Math.round(Math.cos(angle) * interieur),
                        y + (int) Math.round(Math.sin(angle) * interieur),
                        x + (int) Math.round(Math.cos(angle) * exterieur),
                        y + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        /** Projectile de la compétence joueur : boule de feu ou trois flèches. */
        private void dessinerProjectileSpecialJoueur(Graphics2D g, int debutZone, int zone,
                                                     int hauteur, int cibleX, int cibleY) {
            double progression = Math.max(0, Math.min(1, projectileSpecialJoueur));
            int departX = debutZone + (int) (zone * 0.62);
            int departY = hauteur / 2 - (int) (hauteur * 0.12);
            int x = departX + (int) Math.round((cibleX - departX) * progression);
            int y = departY + (int) Math.round((cibleY - departY) * progression
                    - Math.sin(progression * Math.PI) * hauteur * 0.10);
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
            if (styleSpecialJoueur == StyleSpecial.TIR_MULTIPLE) {
                double angle = Math.atan2(cibleY - departY, cibleX - departX);
                copie.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                for (int i = -1; i <= 1; i++) {
                    Graphics2D fleche = (Graphics2D) copie.create();
                    fleche.rotate(angle, x, y + i * 12);
                    fleche.setColor(new Color(150, 255, 220, 245));
                    fleche.drawLine(x + 22, y + i * 12, x - 20, y + i * 12);
                    fleche.setColor(new Color(240, 255, 250, 250));
                    fleche.drawLine(x + 22, y + i * 12, x + 12, y + i * 12 - 8);
                    fleche.drawLine(x + 22, y + i * 12, x + 12, y + i * 12 + 8);
                    fleche.dispose();
                }
            } else {
                int rayon = 13;
                copie.setPaint(new GradientPaint(x - rayon, y - rayon,
                        new Color(255, 244, 190, 250), x + rayon, y + rayon,
                        new Color(235, 70, 30, 245)));
                copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
                copie.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                copie.setColor(new Color(255, 160, 60, 245));
                copie.drawOval(x - rayon - 6, y - rayon - 6,
                        2 * rayon + 12, 2 * rayon + 12);
                copie.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    copie.drawLine(x + (int) Math.round(Math.cos(angle) * (rayon + 8)),
                            y + (int) Math.round(Math.sin(angle) * (rayon + 8)),
                            x + (int) Math.round(Math.cos(angle) * (rayon + 18)),
                            y + (int) Math.round(Math.sin(angle) * (rayon + 18)));
                }
            }
            copie.dispose();
        }

        /** Impact de la compétence joueur sur l'adversaire, au moment du calcul. */
        private void dessinerImpactSpecialJoueur(Graphics2D g, int x, int y,
                                                 int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(flashAdversaireSpecial, explosionSpecialJoueur)));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 7f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int rayon = 14 + (int) Math.round(70 * intensite);
            copie.setPaint(new GradientPaint(x, y - rayon,
                    new Color(255, 244, 180, 60), x, y + rayon,
                    styleSpecialJoueur == StyleSpecial.BOULE_DE_FEU
                            ? new Color(235, 70, 30, 155) : new Color(230, 55, 55, 155)));
            copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
            copie.setColor(new Color(255, 246, 215, 245));
            copie.draw(new Arc2D.Double(x - rayon, y - rayon,
                    2 * rayon, 2 * rayon, 145, 300, Arc2D.OPEN));
            if (styleSpecialJoueur == StyleSpecial.TIR_MULTIPLE) {
                copie.setStroke(new BasicStroke(2f));
                for (int i = -1; i <= 1; i++) {
                    copie.drawOval(x + i * 14 - 8, y + i * 7 - 8, 16, 16);
                }
            } else {
                copie.setStroke(new BasicStroke(Math.max(1f, 3f * (float) intensite)));
                for (int i = 0; i < 10; i++) {
                    double angle = i * Math.PI / 5;
                    copie.drawLine(x + (int) Math.round(Math.cos(angle) * rayon * 0.6),
                            y + (int) Math.round(Math.sin(angle) * rayon * 0.6),
                            x + (int) Math.round(Math.cos(angle) * (rayon + 12)),
                            y + (int) Math.round(Math.sin(angle) * (rayon + 12)));
                }
            }
            copie.dispose();
        }

        /** Colonne de lumière dorée matérialisant le soin sur le joueur. */
        private void dessinerSoinJoueur(Graphics2D g, int debutZone, int zone,
                                        int hauteur, int largeurImage, int hauteurImage) {
            double intensite = Math.max(0, Math.min(1, soinSpecialJoueur));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage;
            int centreX = x + largeurImage / 2;
            int haut = Math.max(4, y - (int) (hauteurImage * 0.12 * intensite));
            int bas = y + (int) (hauteurImage * 0.34);
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 238, 160, 245));
            copie.drawLine(centreX, bas, centreX, haut);
            copie.drawLine(centreX - 12, bas - 14, centreX + 12, bas - 14);
            copie.setColor(new Color(255, 250, 220, 250));
            copie.fillOval(centreX - 6, haut - 6, 12, 12);
            copie.setStroke(new BasicStroke(2f));
            copie.draw(new Arc2D.Double(centreX - 26, centreY(haut, bas) - 26,
                    52, 52, 20, 320, Arc2D.OPEN));
            copie.dispose();
        }

        private static int centreY(int haut, int bas) {
            return (haut + bas) / 2;
        }

        /** Dispatch graphique : un seul point d'entrée pour les quatre styles. */
        private void dessinerEffetsDefense(Graphics2D g, int debutZone, int zone,
                                           int hauteur, int largeurImage, int hauteurImage) {
            if (styleDefense == null) {
                return;
            }
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage;
            switch (styleDefense) {
                case GUERRIER:
                    if (intensiteAura > 0) {
                        dessinerAuraDefense(g, x, y, largeurImage, hauteurImage);
                    }
                    if (blocageDefense > 0 || etincellesDefense > 0) {
                        dessinerEtincellesGuerrier(g, x, y, largeurImage, hauteurImage);
                    }
                    break;
                case MAGE:
                    if (cercleMagique > 0) {
                        dessinerCercleMagique(g, x, y + hauteurImage,
                                largeurImage, hauteurImage);
                    }
                    if (intensiteAura > 0) {
                        dessinerBouclierMage(g, x, y, largeurImage, hauteurImage);
                    }
                    break;
                case ARCHER:
                    if (afterimageDefense > 0) {
                        dessinerSillageArcher(g, x, y, largeurImage, hauteurImage);
                    }
                    break;
                case PALADIN:
                    if (intensiteAura > 0) {
                        dessinerAuraSacree(g, x, y, largeurImage, hauteurImage);
                    }
                    if (symboleSacre > 0) {
                        dessinerSymboleSacre(g, x, y, largeurImage, hauteurImage);
                    }
                    break;
                default:
                    break;
            }
        }

        /** Guerrier : contact d'épée, court arc de blocage et étincelles d'acier. */
        private void dessinerEtincellesGuerrier(Graphics2D g, int x, int y,
                                                int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(blocageDefense, etincellesDefense)));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(1.5f, 2.5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int contactX = x + largeur + (int) (largeur * 0.08);
            int contactY = y + hauteur / 2;
            if (blocageDefense > 0) {
                copie.setColor(new Color(255, 246, 210, 235));
                copie.draw(new Arc2D.Double(contactX - largeur * 0.18,
                        contactY - hauteur * 0.30, largeur * 0.36, hauteur * 0.60,
                        -85, 170, Arc2D.OPEN));
            }
            for (int i = 0; i < 9; i++) {
                double angle = -1.0 + i * 0.25;
                int interieur = 5 + i % 3 * 3;
                int exterieur = 16 + i % 4 * 6;
                copie.setColor(i % 2 == 0
                        ? new Color(255, 252, 228, 245) : new Color(255, 205, 120, 240));
                copie.drawLine(
                        contactX + (int) Math.round(Math.cos(angle) * interieur),
                        contactY + (int) Math.round(Math.sin(angle) * interieur),
                        contactX + (int) Math.round(Math.cos(angle) * exterieur),
                        contactY + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        /** Mage : dôme violet translucide, contour lumineux et motes de mana. */
        private void dessinerBouclierMage(Graphics2D g, int x, int y,
                                          int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, intensiteAura));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));

            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.44);
            int rayonX = Math.max(20, (int) (largeur * 0.66));
            int rayonY = Math.max(28, (int) (hauteur * 0.42));
            copie.setPaint(new GradientPaint(centreX, centreY - rayonY,
                    new Color(180, 110, 255, 25),
                    centreX, centreY + rayonY, new Color(105, 45, 200, 95)));
            copie.fillOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);

            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(205, 140, 255, 240));
            copie.drawOval(centreX - rayonX, centreY - rayonY, 2 * rayonX, 2 * rayonY);
            copie.setColor(new Color(240, 205, 255, 250));
            copie.draw(new Arc2D.Double(centreX + rayonX * 0.30,
                    centreY - rayonY * 0.70, rayonX * 0.95, rayonY * 1.40,
                    -80, 160, Arc2D.OPEN));

            if (particulesDefense) {
                copie.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 14; i++) {
                    double angle = i * Math.PI / 7 + (1 - intensite) * 0.5;
                    int px = centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.94);
                    int py = centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.94);
                    int taille = 3 + i % 3;
                    copie.setColor(i % 2 == 0
                            ? new Color(235, 190, 255, 245) : new Color(255, 245, 255, 250));
                    copie.fillOval(px - taille / 2, py - taille / 2, taille, taille);
                }
            }
            copie.dispose();
        }

        /** Mage : cercle d'invocation au sol, visible avant la garde métier. */
        private void dessinerCercleMagique(Graphics2D g, int x, int y,
                                           int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, cercleMagique));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.85 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(1f, 3f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(190, 110, 255, 225));

            int centreX = x + largeur / 2;
            int centreY = Math.min(y + 4, hauteur - 8);
            int rayonX = Math.max(20, (int) (largeur * 0.62));
            int rayonY = Math.max(7, (int) (hauteur * 0.045));
            copie.drawOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            copie.setColor(new Color(235, 195, 255, 220));
            copie.draw(new Arc2D.Double(centreX - rayonX * 0.72,
                    centreY - rayonY * 0.72, rayonX * 1.44, rayonY * 1.44,
                    25, 310, Arc2D.OPEN));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                copie.drawLine(centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.45),
                        centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.45),
                        centreX + (int) Math.round(Math.cos(angle) * rayonX),
                        centreY + (int) Math.round(Math.sin(angle) * rayonY));
            }
            copie.dispose();
        }

        /** Archer : traînée lumineuse qui accompagne les images rémanentes. */
        private void dessinerSillageArcher(Graphics2D g, int x, int y,
                                           int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, afterimageDefense));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.6 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(1f, 3f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(150, 255, 220, 210));
            int centreY = y + (int) (hauteur * 0.52);
            for (int i = 0; i < 5; i++) {
                int ligneY = centreY + i * 9 - 18;
                int debut = x + (int) (largeur * 0.04 * i);
                int fin = debut + (int) (largeur * (0.16 + 0.07 * i) * intensite);
                copie.drawLine(debut, ligneY, fin, ligneY);
            }
            copie.dispose();
        }

        /** Paladin : aura sacrée dorée, plus pure que le bleu du Guerrier. */
        private void dessinerAuraSacree(Graphics2D g, int x, int y,
                                        int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, intensiteAura));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));

            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.42);
            int rayonX = Math.max(20, (int) (largeur * 0.64));
            int rayonY = Math.max(26, (int) (hauteur * 0.40));
            copie.setPaint(new GradientPaint(centreX, centreY - rayonY,
                    new Color(255, 246, 200, 30),
                    centreX, centreY + rayonY, new Color(255, 190, 70, 95)));
            copie.fillOval(centreX - rayonX, centreY - rayonY, 2 * rayonX, 2 * rayonY);

            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 216, 120, 240));
            copie.drawOval(centreX - rayonX, centreY - rayonY, 2 * rayonX, 2 * rayonY);
            if (particulesDefense) {
                copie.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6 + (1 - intensite) * 0.4;
                    int px = centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.95);
                    int py = centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.95);
                    int taille = 3 + i % 3;
                    copie.setColor(i % 2 == 0
                            ? new Color(255, 248, 210, 250) : new Color(255, 205, 105, 245));
                    copie.fillOval(px - taille / 2, py - taille / 2, taille, taille);
                }
            }
            copie.dispose();
        }

        /** Paladin : croix lumineuse et halo de protection au-dessus du bouclier. */
        private void dessinerSymboleSacre(Graphics2D g, int x, int y,
                                          int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, symboleSacre));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.30);
            int taille = Math.max(14,
                    (int) (Math.min(largeur, hauteur) * 0.28 * intensite));
            copie.setColor(new Color(255, 250, 220, 245));
            copie.fillRect(centreX - taille / 6, centreY - taille / 2,
                    Math.max(2, taille / 3), taille);
            copie.fillRect(centreX - taille / 2, centreY - taille / 6,
                    taille, Math.max(2, taille / 3));
            copie.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 226, 145, 235));
            copie.draw(new Arc2D.Double(centreX - taille * 0.9,
                    centreY - taille * 0.9, taille * 1.8, taille * 1.8,
                    20, 320, Arc2D.OPEN));
            copie.dispose();
        }

        /**
         * Aura de protection du Guerrier : halo bleu, contour doré, bouclier
         * avant et éclats. Tout est dessiné avec transparence, uniquement
         * pendant l'animation ; aucun pixel ne représente un bonus persistant.
         */
        private void dessinerAuraDefense(Graphics2D g, int x, int y,
                                         int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, intensiteAura));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.85 * intensite)));

            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.42);
            int rayonX = Math.max(18, (int) (largeur * 0.62));
            int rayonY = Math.max(24, (int) (hauteur * 0.38));

            copie.setPaint(new GradientPaint(centreX, centreY - rayonY,
                    new Color(120, 220, 255, 20),
                    centreX, centreY + rayonY, new Color(70, 150, 255, 80)));
            copie.fillOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);

            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(130, 225, 255, 230));
            copie.drawOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            copie.setColor(new Color(255, 228, 150, 230));
            copie.draw(new Arc2D.Double(centreX - rayonX * 0.86,
                    centreY - rayonY * 0.86, rayonX * 1.72, rayonY * 1.72,
                    35, 290, Arc2D.OPEN));
            copie.setColor(new Color(255, 244, 205, 240));
            copie.draw(new Arc2D.Double(centreX + rayonX * 0.35,
                    centreY - rayonY * 0.72, rayonX * 0.95, rayonY * 1.44,
                    -75, 150, Arc2D.OPEN));

            if (particulesDefense) {
                copie.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6 + (1 - intensite) * 0.4;
                    int px = centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.96);
                    int py = centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.96);
                    int taille = 3 + i % 3;
                    copie.setColor(i % 2 == 0
                            ? new Color(255, 236, 170, 245)
                            : new Color(160, 235, 255, 245));
                    copie.fillOval(px - taille / 2, py - taille / 2, taille, taille);
                }
            }
            copie.dispose();
        }

        /** Éclair de coup : deux arcs lumineux et quelques éclats, sans fond opaque. */
        private void dessinerImpact(Graphics2D g, int x, int y) {
            double intensite = Math.max(0, Math.min(1, intensiteFlash));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int rayon = (int) Math.round(70 * intensite) + 10;

            copie.setColor(new Color(255, 244, 196));
            copie.draw(new Arc2D.Double(x - rayon, y - rayon, 2 * rayon, 2 * rayon,
                    18, 124, Arc2D.OPEN));
            copie.setColor(new Color(255, 184, 72));
            copie.draw(new Arc2D.Double(x - rayon * 0.72, y - rayon * 0.72,
                    rayon * 1.44, rayon * 1.44, 198, 116, Arc2D.OPEN));

            copie.setStroke(new BasicStroke(Math.max(1f, 2f * (float) intensite)));
            copie.setColor(new Color(255, 220, 130));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                int interieur = rayon / 2;
                int exterieur = rayon + 8;
                copie.drawLine(x + (int) Math.round(Math.cos(angle) * interieur),
                        y + (int) Math.round(Math.sin(angle) * interieur),
                        x + (int) Math.round(Math.cos(angle) * exterieur),
                        y + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        /** Dispatch des effets portés par la riposte de l'adversaire. */
        private void dessinerEffetsEnnemi(Graphics2D g, int debutZone, int zone,
                                          int hauteur, int largeurImage, int hauteurImage) {
            int x = debutZone + (zone - largeurImage) / 2;
            int y = hauteur - 12 - hauteurImage;
            if (auraEnnemi > 0 || gardeEnnemi > 0 || soinEnnemi > 0) {
                dessinerAuraAdversaire(g, x, y, largeurImage, hauteurImage);
            }
            if (soinEnnemi > 0 || styleSpecialEnnemi == StyleSpecial.SOIN_SACRE) {
                dessinerSoinAdversaire(g, x, y, largeurImage, hauteurImage);
            }
            if (preparationEnnemi <= 0 && frappeEnnemi <= 0) {
                return;
            }
            switch (styleSpecialEnnemi) {
                case COUP_PUISSANT:
                    dessinerCoupPuissant(g, x, y, largeurImage, hauteurImage);
                    break;
                case BOULE_DE_FEU:
                    dessinerBouleDeFeu(g, x, y, largeurImage, hauteurImage);
                    break;
                case TIR_MULTIPLE:
                    dessinerTirMultiple(g, x, y, largeurImage, hauteurImage);
                    break;
                default:
                    dessinerArmeAdversaire(g, x, y, largeurImage, hauteurImage);
                    break;
            }
        }

        /** Préparation d'arme générique, colorée selon la classe réelle. */
        private void dessinerArmeAdversaire(Graphics2D g, int x, int y,
                                            int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationEnnemi, frappeEnnemi)));
            if (intensite <= 0) {
                return;
            }
            Color couleur = styleAttaqueEnnemi == StyleAttaque.MAGE
                    ? new Color(255, 120, 80, 240)
                    : styleAttaqueEnnemi == StyleAttaque.ARCHER
                            ? new Color(255, 220, 110, 240)
                            : styleAttaqueEnnemi == StyleAttaque.PALADIN
                                    ? new Color(255, 236, 150, 240)
                                    : new Color(255, 95, 95, 240);
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.9 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int contactX = x - (int) (largeur * 0.06);
            int contactY = y + (int) (hauteur * 0.42);
            copie.setColor(couleur);
            copie.draw(new Arc2D.Double(contactX - largeur * 0.34,
                    contactY - hauteur * 0.30, largeur * 0.68, hauteur * 0.60,
                    215, 145, Arc2D.OPEN));
            copie.setColor(new Color(255, 246, 215, 235));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.22,
                    contactY - hauteur * 0.20, largeur * 0.44, hauteur * 0.40,
                    200, 120, Arc2D.OPEN));
            copie.dispose();
        }

        /** Guerrier : onde de choc rouge et éclats d'acier de Coup puissant. */
        private void dessinerCoupPuissant(Graphics2D g, int x, int y,
                                          int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(preparationEnnemi, frappeEnnemi)));
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 8f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int contactX = x - (int) (largeur * 0.08);
            int contactY = y + (int) (hauteur * 0.42);
            copie.setPaint(new GradientPaint((float) contactX,
                    (float) (contactY - hauteur * 0.30),
                    new Color(255, 90, 70, 40), (float) contactX,
                    (float) (contactY + hauteur * 0.30),
                    new Color(190, 25, 35, 150)));
            copie.fillOval((int) (contactX - largeur * 0.34),
                    (int) (contactY - hauteur * 0.30),
                    (int) (largeur * 0.68), (int) (hauteur * 0.60));
            copie.setColor(new Color(255, 80, 70, 245));
            copie.draw(new Arc2D.Double(contactX - largeur * 0.44,
                    contactY - hauteur * 0.40, largeur * 0.88, hauteur * 0.80,
                    205, 150, Arc2D.OPEN));
            copie.setStroke(new BasicStroke(Math.max(1f, 2f * (float) intensite)));
            for (int i = 0; i < 10; i++) {
                double angle = Math.PI - i * 0.22;
                int interieur = 8 + i % 3 * 4;
                int exterieur = 26 + i % 4 * 8;
                copie.setColor(i % 2 == 0
                        ? new Color(255, 242, 210, 245) : new Color(255, 145, 90, 240));
                copie.drawLine(contactX + (int) Math.round(Math.cos(angle) * interieur),
                        contactY + (int) Math.round(Math.sin(angle) * interieur),
                        contactX + (int) Math.round(Math.cos(angle) * exterieur),
                        contactY + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        /** Mage : boule de feu orange tenue avant le lancement. */
        private void dessinerBouleDeFeu(Graphics2D g, int x, int y,
                                        int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, preparationEnnemi));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            int centreX = x - (int) (largeur * 0.06);
            int centreY = y + (int) (hauteur * 0.36);
            int rayon = 8 + (int) Math.round(20 * intensite);
            copie.setPaint(new GradientPaint(centreX - rayon, centreY - rayon,
                    new Color(255, 244, 190, 250), centreX + rayon, centreY + rayon,
                    new Color(235, 70, 30, 245)));
            copie.fillOval(centreX - rayon, centreY - rayon, 2 * rayon, 2 * rayon);
            copie.setStroke(new BasicStroke(Math.max(1.5f, 4f * (float) intensite)));
            copie.setColor(new Color(255, 160, 60, 245));
            copie.drawOval(centreX - rayon - 5, centreY - rayon - 5,
                    2 * rayon + 10, 2 * rayon + 10);
            copie.dispose();
        }

        /** Archer : trois arcs superposés, un par flèche de Tir multiple. */
        private void dessinerTirMultiple(Graphics2D g, int x, int y,
                                         int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, preparationEnnemi));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 4f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int arcX = x - (int) (largeur * 0.08);
            int arcY = y + (int) (hauteur * 0.40);
            int demieHauteur = Math.max(16, (int) (hauteur * 0.24 * intensite));
            int largeurArc = Math.max(10, (int) (largeur * 0.13));
            for (int i = -1; i <= 1; i++) {
                int decalage = i * Math.max(6, demieHauteur / 3);
                copie.setColor(new Color(255, 214, 120, 240));
                copie.draw(new Arc2D.Double(arcX - largeurArc / 2,
                        arcY + decalage - demieHauteur, largeurArc, 2 * demieHauteur,
                        90, 180, Arc2D.OPEN));
                copie.setColor(new Color(255, 248, 220, 245));
                copie.drawLine(arcX + largeurArc / 2, arcY + decalage,
                        arcX - largeurArc, arcY + decalage);
            }
            copie.dispose();
        }

        /** Aura de garde ou de soin de l'adversaire, sans effet sur le modèle. */
        private void dessinerAuraAdversaire(Graphics2D g, int x, int y,
                                            int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1,
                    Math.max(auraEnnemi, Math.max(gardeEnnemi, soinEnnemi))));
            if (intensite <= 0) {
                return;
            }
            boolean soin = soinEnnemi > 0 || styleSpecialEnnemi == StyleSpecial.SOIN_SACRE;
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.85 * intensite)));
            int centreX = x + largeur / 2;
            int centreY = y + (int) (hauteur * 0.42);
            int rayonX = Math.max(20, (int) (largeur * 0.62));
            int rayonY = Math.max(26, (int) (hauteur * 0.40));
            copie.setPaint(new GradientPaint(centreX, centreY - rayonY,
                    soin ? new Color(255, 248, 200, 35) : new Color(150, 225, 255, 25),
                    centreX, centreY + rayonY,
                    soin ? new Color(255, 185, 60, 100) : new Color(70, 120, 255, 90)));
            copie.fillOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            copie.setStroke(new BasicStroke(Math.max(2f, 5f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(soin ? new Color(255, 216, 120, 240)
                    : new Color(130, 200, 255, 240));
            copie.drawOval(centreX - rayonX, centreY - rayonY,
                    2 * rayonX, 2 * rayonY);
            if (particulesEnnemi) {
                copie.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6;
                    int px = centreX + (int) Math.round(Math.cos(angle) * rayonX * 0.95);
                    int py = centreY + (int) Math.round(Math.sin(angle) * rayonY * 0.95);
                    copie.setColor(soin ? new Color(255, 246, 200, 245)
                            : new Color(190, 235, 255, 245));
                    copie.fillOval(px - 2, py - 2, 4, 4);
                }
            }
            copie.dispose();
        }

        /** Paladin : colonne lumineuse de Soin sacré au-dessus de l'adversaire. */
        private void dessinerSoinAdversaire(Graphics2D g, int x, int y,
                                            int largeur, int hauteur) {
            double intensite = Math.max(0, Math.min(1, soinEnnemi));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.92 * intensite)));
            int centreX = x + largeur / 2;
            int haut = Math.max(4, y - (int) (hauteur * 0.10 * intensite));
            int bas = y + (int) (hauteur * 0.32);
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copie.setColor(new Color(255, 238, 160, 240));
            copie.drawLine(centreX, bas, centreX, haut);
            copie.drawLine(centreX - 10, bas - 12, centreX + 10, bas - 12);
            copie.setColor(new Color(255, 250, 220, 245));
            copie.fillOval(centreX - 5, haut - 5, 10, 10);
            copie.dispose();
        }

        /** Projectile adverse : boule de feu ou trois flèches distinctes. */
        private void dessinerProjectileEnnemi(Graphics2D g, int debutZone, int zone,
                                              int hauteur, int cibleX, int cibleY) {
            double progression = Math.max(0, Math.min(1, projectileEnnemi));
            int departX = debutZone + (int) (zone * 0.42);
            int departY = hauteur / 2 - (int) (hauteur * 0.12);
            int x = departX + (int) Math.round((cibleX - departX) * progression);
            int y = departY + (int) Math.round((cibleY - departY) * progression
                    - Math.sin(progression * Math.PI) * hauteur * 0.08);
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
            if (styleSpecialEnnemi == StyleSpecial.TIR_MULTIPLE) {
                copie.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                for (int i = -1; i <= 1; i++) {
                    int decalage = i * 12;
                    double angle = Math.atan2(cibleY - departY, cibleX - departX);
                    Graphics2D fleche = (Graphics2D) copie.create();
                    fleche.rotate(angle, x, y + decalage);
                    fleche.setColor(new Color(255, 214, 120, 245));
                    fleche.drawLine(x + 20, y + decalage, x - 22, y + decalage);
                    fleche.setColor(new Color(255, 248, 220, 250));
                    fleche.drawLine(x - 22, y + decalage, x - 12, y + decalage - 7);
                    fleche.drawLine(x - 22, y + decalage, x - 12, y + decalage + 7);
                    fleche.dispose();
                }
            } else {
                int rayon = 12;
                copie.setPaint(new GradientPaint(x - rayon, y - rayon,
                        new Color(255, 238, 180, 250), x + rayon, y + rayon,
                        new Color(235, 70, 30, 245)));
                copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
                copie.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                copie.setColor(new Color(255, 160, 60, 245));
                copie.drawOval(x - rayon - 5, y - rayon - 5,
                        2 * rayon + 10, 2 * rayon + 10);
            }
            copie.dispose();
        }

        /** Impact de la riposte adverse, affiché au moment exact du dégât. */
        private void dessinerImpactEnnemi(Graphics2D g, int x, int y) {
            double intensite = Math.max(0, Math.min(1, explosionEnnemi));
            if (intensite <= 0) {
                return;
            }
            Graphics2D copie = (Graphics2D) g.create();
            copie.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    (float) (0.95 * intensite)));
            copie.setStroke(new BasicStroke(Math.max(2f, 6f * (float) intensite),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int rayon = 12 + (int) Math.round(60 * intensite);
            copie.setPaint(new GradientPaint(x, y - rayon,
                    new Color(255, 235, 170, 55), x, y + rayon,
                    new Color(220, 45, 45, 155)));
            copie.fillOval(x - rayon, y - rayon, 2 * rayon, 2 * rayon);
            copie.setColor(new Color(255, 95, 75, 245));
            copie.draw(new Arc2D.Double(x - rayon, y - rayon,
                    2 * rayon, 2 * rayon, 145, 300, Arc2D.OPEN));
            copie.setColor(new Color(255, 248, 215, 250));
            if (styleSpecialEnnemi == StyleSpecial.TIR_MULTIPLE) {
                for (int i = -1; i <= 1; i++) {
                    copie.drawOval(x + i * 12 - 8, y + i * 6 - 8, 16, 16);
                }
            } else {
                copie.draw(new Arc2D.Double(x - rayon * 0.6, y - rayon * 0.6,
                        rayon * 1.2, rayon * 1.2, 20, 320, Arc2D.OPEN));
            }
            copie.setStroke(new BasicStroke(Math.max(1f, 2f * (float) intensite)));
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI / 5;
                int interieur = rayon / 2;
                int exterieur = rayon + 12;
                copie.drawLine(x + (int) Math.round(Math.cos(angle) * interieur),
                        y + (int) Math.round(Math.sin(angle) * interieur),
                        x + (int) Math.round(Math.cos(angle) * exterieur),
                        y + (int) Math.round(Math.sin(angle) * exterieur));
            }
            copie.dispose();
        }

        private void dessinerVs(Graphics2D g, int largeur, int hauteur) {
            String texte = "VS";
            g.setFont(Theme.TITRE_FANTASY.deriveFont(22f));
            FontMetrics metriques = g.getFontMetrics();
            int x = (largeur - metriques.stringWidth(texte)) / 2;
            int y = hauteur / 2 + metriques.getAscent() / 2;
            g.setColor(new Color(0, 0, 0, 150));
            g.drawString(texte, x + 2, y + 2);
            g.setColor(Theme.OR_CLAIR);
            g.drawString(texte, x, y);
        }

        private static boolean egale(String a, String b) {
            return a == null ? b == null : a.equals(b);
        }
    }

    /** HUD compact d'un combattant : identité, PV et ressource, sans sprite. */
    private static class PanneauCombattant extends JPanel {

        private static final long serialVersionUID = 1L;

        private final JLabel nom;
        private final JLabel classe;
        private final JLabel pv;
        private final JLabel ressource;
        private final JLabel competence;
        private final JProgressBar barrePv;
        private final JProgressBar barreRessource;

        PanneauCombattant(String titre) {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

            nom = new JLabel();
            nom.setFont(Theme.TITRE_FANTASY.deriveFont(16f));
            nom.setForeground(Theme.OR_CLAIR);
            classe = new JLabel();
            classe.setFont(Theme.SOUS_TITRE);
            classe.setForeground(Theme.OR);
            pv = new JLabel();
            ressource = new JLabel();
            competence = new JLabel();
            barrePv = new JProgressBar(0, 100);
            barreRessource = new JProgressBar(0, 100);

            JLabel entete = new JLabel(titre, SwingConstants.CENTER);
            entete.setFont(Theme.PETIT);
            entete.setForeground(Theme.TEXTE_ATTENUE);

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = 0;
            c.gridwidth = 2;
            c.anchor = GridBagConstraints.CENTER;
            c.insets = new Insets(0, 0, 1, 0);
            add(entete, c);

            c.gridy = 1;
            c.gridwidth = 1;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(0, 0, 1, 8);
            add(nom, c);
            c.gridx = 1;
            c.anchor = GridBagConstraints.EAST;
            c.insets = new Insets(0, 8, 1, 0);
            add(classe, c);

            c.gridx = 0;
            c.gridy = 2;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(0, 0, 1, 8);
            add(label("POINTS DE VIE"), c);
            c.gridx = 1;
            c.anchor = GridBagConstraints.EAST;
            c.insets = new Insets(0, 8, 1, 0);
            add(pv, c);

            c.gridx = 0;
            c.gridy = 3;
            c.gridwidth = 2;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.CENTER;
            c.insets = new Insets(0, 0, 3, 0);
            barrePv.setForeground(new Color(150, 32, 42));
            barrePv.setBackground(new Color(34, 18, 22));
            barrePv.setBorderPainted(false);
            barrePv.setPreferredSize(new Dimension(10, 8));
            add(barrePv, c);

            c.gridx = 0;
            c.gridy = 4;
            c.gridwidth = 1;
            c.fill = GridBagConstraints.NONE;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(0, 0, 1, 8);
            add(label("RESSOURCE"), c);
            c.gridx = 1;
            c.anchor = GridBagConstraints.EAST;
            c.insets = new Insets(0, 8, 1, 0);
            add(ressource, c);

            c.gridx = 0;
            c.gridy = 5;
            c.gridwidth = 2;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.CENTER;
            c.insets = new Insets(0, 0, 3, 0);
            barreRessource.setForeground(Theme.OR_SOMBRE);
            barreRessource.setBackground(new Color(28, 24, 16));
            barreRessource.setBorderPainted(false);
            barreRessource.setPreferredSize(new Dimension(10, 8));
            add(barreRessource, c);

            c.gridy = 6;
            c.fill = GridBagConstraints.NONE;
            c.insets = new Insets(0, 0, 0, 0);
            add(competence, c);
        }

        void mettreAJour(EtatCombattant etat) {
            nom.setText(etat.getNom());
            classe.setText(etat.getClasse());
            pv.setText(etat.getPointsVie());
            ressource.setText(etat.getRessource());
            competence.setText("Niveau " + etat.getNiveau() + " · " + etat.getInformations()
                    + " · Compétence : " + etat.getCompetence());
            competence.setFont(Theme.PETIT);
            competence.setForeground(Theme.TEXTE_ATTENUE);
            pv.setFont(Theme.NORMAL);
            pv.setForeground(Theme.OR_CLAIR);
            ressource.setFont(Theme.NORMAL);
            ressource.setForeground(Theme.OR_CLAIR);
            barrePv.setValue(etat.getPourcentageVie());
            barreRessource.setValue(etat.getPourcentageRessource());
        }

        /** Ajuste uniquement les barres, sans réécrire les textes PV/ressource. */
        void fixerValeursBarres(int pourcentageVie, int pourcentageRessource) {
            barrePv.setValue(Math.max(0, Math.min(100, pourcentageVie)));
            barreRessource.setValue(Math.max(0, Math.min(100, pourcentageRessource)));
        }

        private static JLabel label(String texte) {
            JLabel label = new JLabel(texte);
            label.setFont(Theme.PETIT);
            label.setForeground(Theme.OR_CLAIR);
            return label;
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

}
