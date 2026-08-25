package sa4.gestion_parkings.ui3d;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

/**
 * Barrière d'accès animée : lisse pivotante rayée, fût gunmetal et feu
 * tricolore LED synchronisé (rouge fermée, vert ouverte, ambre en transit).
 */
class Barriere3D extends Group {

    private final Rotate pivot = new Rotate(0, Rotate.Z_AXIS);
    private final PhongMaterial matFeu;
    private boolean ouverte;

    Barriere3D(double x, double z, double capDegres) {
        setTranslateX(x);
        setTranslateZ(z);
        getTransforms().add(new Rotate(capDegres, Rotate.Y_AXIS));

        // Fût
        Box fut = new Box(0.45, 1.2, 0.45);
        fut.setMaterial(Materiaux.mat(Materiaux.GUNMETAL));
        fut.setTranslateY(-0.6);
        getChildren().add(fut);

        // Feu tricolore LED sur le fût
        matFeu = Materiaux.emissif(Materiaux.CRAMOISI);
        Cylinder feu = new Cylinder(0.14, 0.1);
        feu.setMaterial(matFeu);
        feu.setRotationAxis(Rotate.X_AXIS);
        feu.setRotate(90);
        feu.setTranslateY(-1.05);
        feu.setTranslateZ(0.24);
        getChildren().add(feu);

        // Lisse rayée pivotant autour de l'axe du fût
        Group lisse = new Group();
        lisse.getTransforms().add(pivot);
        for (int i = 0; i < 5; i++) {
            Box segment = new Box(0.7, 0.14, 0.14);
            segment.setMaterial(i % 2 == 0
                    ? Materiaux.emissif(Color.web("#E2E8F0"))
                    : Materiaux.mat(Materiaux.CRAMOISI));
            segment.setTranslateX(0.55 + i * 0.7);
            lisse.getChildren().add(segment);
        }
        lisse.setTranslateY(-1.0);
        getChildren().add(lisse);
    }

    boolean isOuverte() {
        return ouverte;
    }

    /** Lève la lisse (feu ambre pendant le transit, vert une fois ouverte). */
    void ouvrir(Runnable apres) {
        ouverte = true;
        Materiaux.changerEmission(matFeu, Materiaux.AMBRE);
        Timeline levee = new Timeline(new KeyFrame(Duration.millis(650),
                new KeyValue(pivot.angleProperty(), -84, Interpolator.EASE_BOTH)));
        levee.setOnFinished(e -> {
            Materiaux.changerEmission(matFeu, Materiaux.EMERAUDE);
            if (apres != null) {
                apres.run();
            }
        });
        levee.play();
    }

    /** Abaisse la lisse et repasse le feu au rouge. */
    void fermer() {
        ouverte = false;
        Materiaux.changerEmission(matFeu, Materiaux.AMBRE);
        Timeline descente = new Timeline(new KeyFrame(Duration.millis(650),
                new KeyValue(pivot.angleProperty(), 0, Interpolator.EASE_BOTH)));
        descente.setOnFinished(e -> Materiaux.changerEmission(matFeu, Materiaux.CRAMOISI));
        descente.play();
    }
}
