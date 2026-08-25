package sa4.gestion_parkings.ui3d;

import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

import java.util.HashMap;
import java.util.Map;

/**
 * Fabrique de matériaux PBR simplifiés pour la scène 3D : matériaux mats
 * (diffus + spéculaire) et matériaux « émissifs » néon obtenus via une
 * carte de self-illumination 1x1, ce qui les rend lumineux quelle que
 * soit l'exposition de la scène (pucks LED, luminaires, feux des véhicules).
 */
final class Materiaux {

    /** Palette stricte du design system « Parking Command 3D ». */
    static final Color OBSIDIENNE = Color.web("#0A0E17");
    static final Color GUNMETAL = Color.web("#1E293B");
    static final Color NEON_CYAN = Color.web("#00F0FF");
    static final Color EMERAUDE = Color.web("#10B981");
    static final Color AMBRE = Color.web("#F59E0B");
    static final Color CRAMOISI = Color.web("#EF4444");
    static final Color COBALT = Color.web("#3B82F6");

    private static final Map<Color, WritableImage> CARTES_EMISSIVES = new HashMap<>();

    private Materiaux() {
    }

    /** Matériau mat classique (asphalte, carrosseries, piliers). */
    static PhongMaterial mat(Color diffuse) {
        PhongMaterial materiau = new PhongMaterial(diffuse);
        materiau.setSpecularColor(diffuse.deriveColor(0, 1, 1.4, 1));
        materiau.setSpecularPower(24);
        return materiau;
    }

    /** Matériau brillant à forte réflexion spéculaire (flaques, vitres). */
    static PhongMaterial brillant(Color diffuse, Color reflet) {
        PhongMaterial materiau = new PhongMaterial(diffuse);
        materiau.setSpecularColor(reflet);
        materiau.setSpecularPower(6);
        return materiau;
    }

    /** Matériau néon auto-illuminé : visible plein feu même de nuit. */
    static PhongMaterial emissif(Color couleur) {
        PhongMaterial materiau = new PhongMaterial(couleur);
        materiau.setSelfIlluminationMap(carteEmissive(couleur));
        return materiau;
    }

    /** Remplace la couleur émissive d'un matériau néon existant. */
    static void changerEmission(PhongMaterial materiau, Color couleur) {
        materiau.setDiffuseColor(couleur);
        materiau.setSelfIlluminationMap(carteEmissive(couleur));
    }

    private static WritableImage carteEmissive(Color couleur) {
        return CARTES_EMISSIVES.computeIfAbsent(couleur, c -> {
            WritableImage image = new WritableImage(1, 1);
            image.getPixelWriter().setColor(0, 0, c);
            return image;
        });
    }
}
