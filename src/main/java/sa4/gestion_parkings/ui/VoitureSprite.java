package sa4.gestion_parkings.ui;

import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

/**
 * Silhouette 2D d'une voiture vue du dessus, nez vers le haut (rotation 0).
 * Carrosserie, vitres, phares, feux arrière et roues sont dessinés en formes
 * vectorielles JavaFX ; la couleur de carrosserie varie selon la plaque.
 * Le sprite est centré sur (0,0) : il se positionne via translateX/translateY.
 */
public class VoitureSprite extends Group {

    /** Largeur et longueur logiques du véhicule (pixels du plan). */
    public static final double LARGEUR = 34;
    public static final double LONGUEUR = 58;

    private static final Color[] PALETTE = {
            Color.web("#e74c3c"), Color.web("#3498db"), Color.web("#f1c40f"),
            Color.web("#9b59b6"), Color.web("#e67e22"), Color.web("#1abc9c"),
            Color.web("#95a5a6"), Color.web("#2c3e50"), Color.web("#c0392b"),
            Color.web("#27ae60")
    };

    private final String plaque;

    public VoitureSprite(String plaque, boolean abonne) {
        this.plaque = plaque;
        Color carrosserie = PALETTE[Math.floorMod(plaque.hashCode(), PALETTE.length)];

        // Roues (dépassent légèrement de la carrosserie)
        for (double dx : new double[]{-LARGEUR / 2, LARGEUR / 2 - 5}) {
            for (double dy : new double[]{-LONGUEUR / 2 + 8, LONGUEUR / 2 - 16}) {
                Rectangle roue = new Rectangle(dx - 1.5, dy, 8, 12);
                roue.setFill(Color.web("#111418"));
                roue.setArcWidth(4);
                roue.setArcHeight(4);
                getChildren().add(roue);
            }
        }

        // Carrosserie
        Rectangle corps = new Rectangle(-LARGEUR / 2, -LONGUEUR / 2, LARGEUR, LONGUEUR);
        corps.setArcWidth(16);
        corps.setArcHeight(20);
        corps.setFill(carrosserie);
        corps.setStroke(carrosserie.darker());
        corps.setStrokeWidth(1.5);

        // Pare-brise avant et lunette arrière
        Rectangle pareBrise = new Rectangle(-LARGEUR / 2 + 5, -LONGUEUR / 2 + 12, LARGEUR - 10, 10);
        pareBrise.setArcWidth(8);
        pareBrise.setArcHeight(8);
        pareBrise.setFill(Color.web("#aee3f5", 0.9));

        Rectangle lunette = new Rectangle(-LARGEUR / 2 + 5, LONGUEUR / 2 - 20, LARGEUR - 10, 8);
        lunette.setArcWidth(8);
        lunette.setArcHeight(8);
        lunette.setFill(Color.web("#aee3f5", 0.75));

        // Toit
        Rectangle toit = new Rectangle(-LARGEUR / 2 + 4, -LONGUEUR / 2 + 24, LARGEUR - 8, LONGUEUR - 46);
        toit.setArcWidth(10);
        toit.setArcHeight(10);
        toit.setFill(carrosserie.deriveColor(0, 1.0, 1.15, 1.0));

        // Reflet diagonal sur le pare-brise
        javafx.scene.shape.Polygon reflet = new javafx.scene.shape.Polygon(
                -LARGEUR / 2 + 6, -LONGUEUR / 2 + 21,
                -LARGEUR / 2 + 13, -LONGUEUR / 2 + 12,
                -LARGEUR / 2 + 18, -LONGUEUR / 2 + 12,
                -LARGEUR / 2 + 9, -LONGUEUR / 2 + 21);
        reflet.setFill(Color.web("#ffffff", 0.35));

        // Phares avant allumés (halo doux) et feux arrière rouges
        javafx.scene.effect.DropShadow halo = new javafx.scene.effect.DropShadow(9, Color.web("#fff3b0"));
        Circle phareGauche = new Circle(-LARGEUR / 2 + 6, -LONGUEUR / 2 + 3, 3, Color.web("#fff8c9"));
        Circle phareDroit = new Circle(LARGEUR / 2 - 6, -LONGUEUR / 2 + 3, 3, Color.web("#fff8c9"));
        phareGauche.setEffect(halo);
        phareDroit.setEffect(halo);
        Circle feuGauche = new Circle(-LARGEUR / 2 + 6, LONGUEUR / 2 - 3, 2.5, Color.web("#ff5b4d"));
        Circle feuDroit = new Circle(LARGEUR / 2 - 6, LONGUEUR / 2 - 3, 2.5, Color.web("#ff5b4d"));
        feuGauche.setEffect(new javafx.scene.effect.DropShadow(6, Color.web("#ff5b4d")));
        feuDroit.setEffect(new javafx.scene.effect.DropShadow(6, Color.web("#ff5b4d")));

        getChildren().addAll(corps, pareBrise, lunette, toit, reflet,
                phareGauche, phareDroit, feuGauche, feuDroit);

        setCursor(Cursor.HAND);
        Tooltip infobulle = new Tooltip(plaque + (abonne ? " (abonné)" : ""));
        infobulle.setShowDelay(javafx.util.Duration.millis(150));
        Tooltip.install(this, infobulle);
    }

    public String getPlaque() {
        return plaque;
    }
}
