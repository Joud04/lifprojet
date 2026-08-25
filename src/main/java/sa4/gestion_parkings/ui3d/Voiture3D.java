package sa4.gestion_parkings.ui3d;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

/**
 * Véhicule 3D différencié (berline, SUV électrique, van utilitaire,
 * supercar VIP), nez orienté vers +Z à cap 0. Éclairage dynamique complet :
 * phares avec cônes lumineux, feux stop au freinage, clignotants ambre à
 * 4 Hz pendant l'insertion et feux de recul blancs en marche arrière.
 *
 * <p>Structure : ce Group porte translation + cap (rotation Y) ; un groupe
 * interne « caisse » porte le roulis (rotation Z) dans les virages.</p>
 */
class Voiture3D extends Group {

    enum Modele { BERLINE, SUV_ELECTRIQUE, VAN, SUPERCAR_VIP }

    private static final Color[] TEINTES = {
            Color.web("#C0392B"), Color.web("#2980B9"), Color.web("#7F8C8D"),
            Color.web("#8E44AD"), Color.web("#16A085"), Color.web("#2C3E50"),
            Color.web("#D35400"), Color.web("#95A5A6")
    };

    private final String plaque;
    private final Modele modele;
    private final Group caisse = new Group();
    private final Rotate cap = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate roulis = new Rotate(0, Rotate.Z_AXIS);

    private final Group conesPhares = new Group();
    private final PhongMaterial matFeuxStop;
    private final PhongMaterial matRecul;
    private final Group clignotants = new Group();
    private final Timeline cadenceClignotants;

    Voiture3D(String plaque, Modele modele) {
        this.plaque = plaque;
        this.modele = modele;
        getTransforms().add(cap);
        caisse.getTransforms().add(roulis);
        getChildren().add(caisse);

        double longueur = switch (modele) {
            case VAN -> 4.6;
            case SUPERCAR_VIP -> 4.4;
            default -> 4.0;
        };
        double largeur = modele == Modele.VAN ? 2.0 : 1.8;
        double hauteurCorps = switch (modele) {
            case SUV_ELECTRIQUE -> 0.85;
            case VAN -> 1.1;
            case SUPERCAR_VIP -> 0.5;
            default -> 0.6;
        };
        Color teinte = switch (modele) {
            case SUPERCAR_VIP -> Color.web("#F59E0B");
            case SUV_ELECTRIQUE -> Color.web("#00F0FF").deriveColor(0, 0.7, 0.55, 1);
            default -> TEINTES[Math.floorMod(plaque.hashCode(), TEINTES.length)];
        };

        // ---- Corps principal ----
        Box corps = new Box(largeur, hauteurCorps, longueur);
        corps.setMaterial(Materiaux.mat(teinte));
        corps.setTranslateY(-hauteurCorps / 2 - 0.25);
        caisse.getChildren().add(corps);

        // ---- Cabine / vitrage teinté ----
        if (modele != Modele.VAN) {
            double hCabine = modele == Modele.SUPERCAR_VIP ? 0.35 : 0.5;
            Box cabine = new Box(largeur - 0.35, hCabine,
                    modele == Modele.SUPERCAR_VIP ? 1.6 : 2.0);
            cabine.setMaterial(Materiaux.brillant(Color.web("#16202F"), Color.web("#9BD8EA")));
            cabine.setTranslateY(-hauteurCorps - 0.25 - hCabine / 2);
            cabine.setTranslateZ(modele == Modele.SUPERCAR_VIP ? -0.3 : -0.2);
            caisse.getChildren().add(cabine);
        } else {
            Box pareBrise = new Box(largeur - 0.3, 0.5, 0.08);
            pareBrise.setMaterial(Materiaux.brillant(Color.web("#16202F"), Color.web("#9BD8EA")));
            pareBrise.setTranslateY(-hauteurCorps - 0.1);
            pareBrise.setTranslateZ(longueur / 2 - 0.6);
            caisse.getChildren().add(pareBrise);
        }

        // ---- Signature lumineuse par modèle ----
        if (modele == Modele.SUV_ELECTRIQUE) {
            Box bandeau = new Box(largeur + 0.02, 0.06, 0.4);
            bandeau.setMaterial(Materiaux.emissif(Materiaux.NEON_CYAN));
            bandeau.setTranslateY(-0.18);
            caisse.getChildren().add(bandeau);
        }
        if (modele == Modele.SUPERCAR_VIP) {
            Box liseret = new Box(0.12, 0.04, longueur - 0.4);
            liseret.setMaterial(Materiaux.emissif(Color.web("#FFD700")));
            liseret.setTranslateY(-hauteurCorps - 0.28);
            caisse.getChildren().add(liseret);
        }

        // ---- Roues ----
        PhongMaterial pneu = Materiaux.mat(Color.web("#0B0F16"));
        for (double dz : new double[]{longueur / 2 - 0.75, -longueur / 2 + 0.75}) {
            for (double dx : new double[]{-largeur / 2, largeur / 2}) {
                Cylinder roue = new Cylinder(0.34, 0.24);
                roue.setMaterial(pneu);
                roue.setRotationAxis(Rotate.Z_AXIS);
                roue.setRotate(90);
                roue.setTranslateX(dx);
                roue.setTranslateY(-0.34);
                roue.setTranslateZ(dz);
                caisse.getChildren().add(roue);
            }
        }

        // ---- Phares avant + cônes lumineux ----
        PhongMaterial matPhare = Materiaux.emissif(Color.web("#FFF6C8"));
        for (double dx : new double[]{-largeur / 2 + 0.35, largeur / 2 - 0.35}) {
            Box phare = new Box(0.3, 0.14, 0.06);
            phare.setMaterial(matPhare);
            phare.setTranslateX(dx);
            phare.setTranslateY(-0.55);
            phare.setTranslateZ(longueur / 2 + 0.02);
            caisse.getChildren().add(phare);

            Cylinder cone = new Cylinder(0.55, 3.4);
            cone.setMaterial(Materiaux.emissif(Color.web("#FFF6C8")));
            cone.setOpacity(0.10);
            cone.setRotationAxis(Rotate.X_AXIS);
            cone.setRotate(90);
            cone.setTranslateX(dx);
            cone.setTranslateY(-0.4);
            cone.setTranslateZ(longueur / 2 + 1.7);
            conesPhares.getChildren().add(cone);
        }
        conesPhares.setVisible(false);
        caisse.getChildren().add(conesPhares);

        // ---- Feux stop + feux de recul (arrière) ----
        matFeuxStop = Materiaux.mat(Color.web("#5A1512"));
        matRecul = Materiaux.mat(Color.web("#3A3F49"));
        for (double dx : new double[]{-largeur / 2 + 0.32, largeur / 2 - 0.32}) {
            Box stop = new Box(0.34, 0.14, 0.06);
            stop.setMaterial(matFeuxStop);
            stop.setTranslateX(dx);
            stop.setTranslateY(-0.55);
            stop.setTranslateZ(-longueur / 2 - 0.02);
            caisse.getChildren().add(stop);

            Box recul = new Box(0.16, 0.1, 0.06);
            recul.setMaterial(matRecul);
            recul.setTranslateX(dx * 0.45);
            recul.setTranslateY(-0.42);
            recul.setTranslateZ(-longueur / 2 - 0.02);
            caisse.getChildren().add(recul);
        }

        // ---- Clignotants ambre (coins), cadence 4 Hz ----
        PhongMaterial matClignotant = Materiaux.emissif(Materiaux.AMBRE);
        for (double dz : new double[]{longueur / 2, -longueur / 2}) {
            for (double dx : new double[]{-largeur / 2, largeur / 2}) {
                Box feu = new Box(0.14, 0.1, 0.1);
                feu.setMaterial(matClignotant);
                feu.setTranslateX(dx);
                feu.setTranslateY(-0.62);
                feu.setTranslateZ(dz);
                clignotants.getChildren().add(feu);
            }
        }
        clignotants.setVisible(false);
        caisse.getChildren().add(clignotants);
        cadenceClignotants = new Timeline(
                new KeyFrame(Duration.ZERO, e -> clignotants.setOpacity(1.0)),
                new KeyFrame(Duration.millis(125), e -> clignotants.setOpacity(0.15)),
                new KeyFrame(Duration.millis(250)));
        cadenceClignotants.setCycleCount(Animation.INDEFINITE);
    }

    String getPlaque() {
        return plaque;
    }

    Modele getModele() {
        return modele;
    }

    Rotate getCap() {
        return cap;
    }

    Rotate getRoulis() {
        return roulis;
    }

    /** Allume / éteint les cônes lumineux des phares (conduite de nuit). */
    void allumerPhares(boolean allumes) {
        conesPhares.setVisible(allumes);
    }

    /** Feux stop incandescents pendant un freinage ou un arrêt barrière. */
    void freiner(boolean actif) {
        Materiaux.changerEmission(matFeuxStop, actif ? Materiaux.CRAMOISI : Color.web("#5A1512"));
        if (!actif) {
            matFeuxStop.setSelfIlluminationMap(null);
        }
    }

    /** Clignotants ambre à 4 Hz pendant l'insertion dans une place. */
    void clignoter(boolean actif) {
        clignotants.setVisible(actif);
        if (actif) {
            cadenceClignotants.play();
        } else {
            cadenceClignotants.stop();
            clignotants.setOpacity(1.0);
        }
    }

    /** Feux de recul blancs en marche arrière. */
    void reculer(boolean actif) {
        Materiaux.changerEmission(matRecul, actif ? Color.WHITE : Color.web("#3A3F49"));
        if (!actif) {
            matRecul.setSelfIlluminationMap(null);
        }
    }

    /** Arrête les animations internes avant retrait de la scène. */
    void liberer() {
        cadenceClignotants.stop();
    }
}
