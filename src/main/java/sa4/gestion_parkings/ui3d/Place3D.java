package sa4.gestion_parkings.ui3d;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import sa4.gestion_parkings.core.TypePlace;

/**
 * Place de stationnement 3D : marquage au sol par type, puck LED émissif
 * pulsant (vert libre, rouge occupé, or VIP, cyan EV, cobalt PMR) et
 * borne de recharge pour les places électriques.
 */
class Place3D extends Group {

    static final double LARGEUR = 2.7;
    static final double LONGUEUR = 4.0;

    private final TypePlace type;
    private final PhongMaterial matPuck;
    private final Cylinder puck;
    private boolean occupee;

    Place3D(TypePlace type, double x, double z, double zPuck) {
        this.type = type;
        setTranslateX(x);
        setTranslateZ(z);

        // Marquage au sol : cadre fin coloré selon le type
        Color teinte = couleurType();
        PhongMaterial matLigne = Materiaux.emissif(teinte.deriveColor(0, 1, 0.55, 1));
        for (double dx : new double[]{-LARGEUR / 2, LARGEUR / 2}) {
            Box ligne = new Box(0.08, 0.02, LONGUEUR);
            ligne.setMaterial(matLigne);
            ligne.setTranslateX(dx);
            ligne.setTranslateY(-0.02);
            getChildren().add(ligne);
        }
        Box fond = new Box(LARGEUR, 0.02, 0.08);
        fond.setMaterial(matLigne);
        fond.setTranslateY(-0.02);
        fond.setTranslateZ(-Math.signum(zPuck) * LONGUEUR / 2);
        getChildren().add(fond);

        // Dalle centrale légèrement teintée pour les places spéciales
        if (type != TypePlace.STANDARD) {
            Box dalle = new Box(LARGEUR - 0.4, 0.015, LONGUEUR - 0.6);
            dalle.setMaterial(Materiaux.mat(teinte.deriveColor(0, 1, 0.35, 1)));
            dalle.setTranslateY(-0.012);
            getChildren().add(dalle);
        }

        // Puck LED côté allée
        puck = new Cylinder(0.32, 0.08);
        matPuck = Materiaux.emissif(Materiaux.EMERAUDE);
        puck.setMaterial(matPuck);
        puck.setTranslateY(-0.06);
        puck.setTranslateZ(zPuck);
        getChildren().add(puck);

        // Borne de recharge EV
        if (type == TypePlace.ELECTRIQUE) {
            Box borne = new Box(0.4, 1.1, 0.25);
            borne.setMaterial(Materiaux.mat(Materiaux.GUNMETAL));
            borne.setTranslateY(-0.55);
            borne.setTranslateZ(-zPuck - 0.4);
            Box ecran = new Box(0.26, 0.3, 0.04);
            ecran.setMaterial(Materiaux.emissif(Materiaux.NEON_CYAN));
            ecran.setTranslateY(-0.85);
            ecran.setTranslateZ(-zPuck - 0.4 + (zPuck > 0 ? -0.13 : 0.13));
            getChildren().addAll(borne, ecran);
        }
    }

    TypePlace getType() {
        return type;
    }

    boolean isOccupee() {
        return occupee;
    }

    /** Met à jour l'état LED depuis un instantané du moteur métier. */
    void majEtat(boolean estOccupee) {
        this.occupee = estOccupee;
        Materiaux.changerEmission(matPuck, estOccupee ? Materiaux.CRAMOISI : couleurLibre());
    }

    /** Pulsation LED pilotée par le AnimationTimer central (phase 0..1). */
    void pulser(double intensite) {
        puck.setScaleX(0.9 + 0.25 * intensite);
        puck.setScaleZ(0.9 + 0.25 * intensite);
        puck.setOpacity(occupee ? 1.0 : 0.65 + 0.35 * intensite);
    }

    private Color couleurLibre() {
        return switch (type) {
            case VIP -> Materiaux.AMBRE;
            case ELECTRIQUE -> Materiaux.NEON_CYAN;
            case HANDICAPE -> Materiaux.COBALT;
            default -> Materiaux.EMERAUDE;
        };
    }

    private Color couleurType() {
        return switch (type) {
            case VIP -> Materiaux.AMBRE;
            case ELECTRIQUE -> Materiaux.NEON_CYAN;
            case HANDICAPE -> Materiaux.COBALT;
            default -> Color.web("#8DA2BF");
        };
    }
}
