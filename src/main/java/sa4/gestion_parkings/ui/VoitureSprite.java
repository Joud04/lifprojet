package sa4.gestion_parkings.ui;

import javafx.animation.FadeTransition;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Voiture 2D vue du dessus, nez vers le haut (rotation 0) : carrosserie
 * sportive, pare-brise teinté avec reflet, jantes, phares avec cône de
 * lumière projeté vers l'avant et feux stop clignotants pendant les
 * manœuvres. Les plaques préfixées {@code LIMO} produisent une limousine
 * dorée allongée (arrivée « Super-VIP »).
 * Centré sur (0,0) : positionnement via translateX/translateY.
 */
public class VoitureSprite extends Group {

    public static final double LARGEUR = 34;
    public static final double LONGUEUR = 58;
    private static final double LONGUEUR_LIMO = 74;

    private static final Color[] PALETTE = {
            Color.web("#e74c3c"), Color.web("#3498db"), Color.web("#f1c40f"),
            Color.web("#9b59b6"), Color.web("#e67e22"), Color.web("#1abc9c"),
            Color.web("#95a5a6"), Color.web("#2c3e50"), Color.web("#c0392b"),
            Color.web("#27ae60")
    };

    private final String plaque;
    private final Polygon coneLumiere;
    private final Circle feuGauche;
    private final Circle feuDroit;

    public VoitureSprite(String plaque, boolean abonne) {
        this.plaque = plaque;
        boolean limousine = plaque.startsWith("LIMO");
        double longueur = limousine ? LONGUEUR_LIMO : LONGUEUR;
        Color carrosserie = limousine
                ? Color.web("#D4AF37")
                : PALETTE[Math.floorMod(plaque.hashCode(), PALETTE.length)];

        // Cône de lumière des phares (projeté devant le nez, activé en roulant)
        coneLumiere = new Polygon(
                -9, -longueur / 2,
                9, -longueur / 2,
                22, -longueur / 2 - 38,
                -22, -longueur / 2 - 38);
        coneLumiere.setFill(new LinearGradient(0, -longueur / 2, 0, -longueur / 2 - 38,
                false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fff8c9", 0.40)),
                new Stop(1, Color.web("#fff8c9", 0.0))));
        coneLumiere.setVisible(false);

        // Roues / jantes
        for (double dx : new double[]{-LARGEUR / 2, LARGEUR / 2 - 5}) {
            for (double dy : new double[]{-longueur / 2 + 8, longueur / 2 - 16}) {
                Rectangle roue = new Rectangle(dx - 1.5, dy, 8, 12);
                roue.setFill(Color.web("#111418"));
                roue.setArcWidth(4);
                roue.setArcHeight(4);
                Rectangle jante = new Rectangle(dx + 0.5, dy + 3.5, 4, 5);
                jante.setFill(Color.web("#8f9aa8"));
                jante.setArcWidth(3);
                jante.setArcHeight(3);
                getChildren().addAll(roue, jante);
            }
        }

        // Carrosserie
        Rectangle corps = new Rectangle(-LARGEUR / 2, -longueur / 2, LARGEUR, longueur);
        corps.setArcWidth(16);
        corps.setArcHeight(20);
        corps.setFill(carrosserie);
        corps.setStroke(carrosserie.darker());
        corps.setStrokeWidth(1.5);
        if (limousine) {
            corps.setEffect(new DropShadow(12, Color.web("#FFD700", 0.8)));
        }

        // Pare-brise teinté et lunette arrière
        Color vitre = limousine ? Color.web("#2b3446", 0.95) : Color.web("#8fd4ef", 0.9);
        Rectangle pareBrise = new Rectangle(-LARGEUR / 2 + 5, -longueur / 2 + 12, LARGEUR - 10, 10);
        pareBrise.setArcWidth(8);
        pareBrise.setArcHeight(8);
        pareBrise.setFill(vitre);

        Rectangle lunette = new Rectangle(-LARGEUR / 2 + 5, longueur / 2 - 20, LARGEUR - 10, 8);
        lunette.setArcWidth(8);
        lunette.setArcHeight(8);
        lunette.setFill(vitre.deriveColor(0, 1, 1, 0.8));

        // Toit
        Rectangle toit = new Rectangle(-LARGEUR / 2 + 4, -longueur / 2 + 24,
                LARGEUR - 8, longueur - 46);
        toit.setArcWidth(10);
        toit.setArcHeight(10);
        toit.setFill(carrosserie.deriveColor(0, 1.0, 1.15, 1.0));

        // Reflet diagonal sur le pare-brise
        Polygon reflet = new Polygon(
                -LARGEUR / 2 + 6, -longueur / 2 + 21,
                -LARGEUR / 2 + 13, -longueur / 2 + 12,
                -LARGEUR / 2 + 18, -longueur / 2 + 12,
                -LARGEUR / 2 + 9, -longueur / 2 + 21);
        reflet.setFill(Color.web("#ffffff", 0.35));

        // Phares avant (halo) et feux stop arrière
        DropShadow halo = new DropShadow(9, Color.web("#fff3b0"));
        Circle phareGauche = new Circle(-LARGEUR / 2 + 6, -longueur / 2 + 3, 3, Color.web("#fff8c9"));
        Circle phareDroit = new Circle(LARGEUR / 2 - 6, -longueur / 2 + 3, 3, Color.web("#fff8c9"));
        phareGauche.setEffect(halo);
        phareDroit.setEffect(halo);
        feuGauche = new Circle(-LARGEUR / 2 + 6, longueur / 2 - 3, 2.5, Color.web("#ff5b4d"));
        feuDroit = new Circle(LARGEUR / 2 - 6, longueur / 2 - 3, 2.5, Color.web("#ff5b4d"));
        feuGauche.setEffect(new DropShadow(6, Color.web("#ff5b4d")));
        feuDroit.setEffect(new DropShadow(6, Color.web("#ff5b4d")));

        getChildren().addAll(coneLumiere, corps, pareBrise, lunette, toit, reflet,
                phareGauche, phareDroit, feuGauche, feuDroit);

        setCursor(Cursor.HAND);
        Tooltip infobulle = new Tooltip(plaque + (abonne ? " (abonné)" : "")
                + (limousine ? " — LIMOUSINE VIP" : ""));
        infobulle.setShowDelay(Duration.millis(150));
        Tooltip.install(this, infobulle);
    }

    public String getPlaque() {
        return plaque;
    }

    /** Allume ou éteint le cône de lumière des phares (véhicule en mouvement). */
    public void allumerCones(boolean allumes) {
        coneLumiere.setVisible(allumes);
    }

    /** Fait clignoter les feux stop (arrêt à une barrière, manœuvre). */
    public void clignoterStops() {
        for (Circle feu : new Circle[]{feuGauche, feuDroit}) {
            FadeTransition clignotement = new FadeTransition(Duration.millis(160), feu);
            clignotement.setFromValue(1.0);
            clignotement.setToValue(0.25);
            clignotement.setCycleCount(6);
            clignotement.setAutoReverse(true);
            clignotement.setOnFinished(e -> feu.setOpacity(1.0));
            clignotement.play();
        }
    }
}
