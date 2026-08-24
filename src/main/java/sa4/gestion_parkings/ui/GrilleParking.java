package sa4.gestion_parkings.ui;

import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.util.Duration;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.TypePlace;

import java.util.HashMap;
import java.util.Map;

/**
 * Vue temps réel d'un parking : grille de places colorées selon leur état
 * (vert = libre, rouge = occupée) avec pictogramme par type de place,
 * compteur de places libres et barre d'occupation.
 * Toutes les mises à jour doivent être faites sur le fil JavaFX.
 */
public class GrilleParking extends VBox {

    private static final Color LIBRE = Color.web("#2ecc71");
    private static final Color OCCUPEE = Color.web("#e74c3c");
    private static final double TAILLE_PLACE = 44;

    private final Parking parking;
    private final Map<Integer, Rectangle> rectangles = new HashMap<>();
    private final Map<Integer, Boolean> derniersEtats = new HashMap<>();
    private final Map<Integer, Tooltip> tooltips = new HashMap<>();
    private final Label compteurLibres = new Label();
    private final Label compteurDetail = new Label();
    private final Rectangle barreOccupation = new Rectangle(0, 8);
    private final Rectangle fondBarre = new Rectangle(220, 8, Color.web("#0f1622"));

    public GrilleParking(Parking parking) {
        this.parking = parking;
        getStyleClass().add("carte-parking");
        setSpacing(12);

        Label nom = new Label(parking.getNom());
        nom.getStyleClass().add("nom-parking");

        compteurLibres.getStyleClass().add("compteur-libre");
        compteurDetail.getStyleClass().add("compteur-capacite");

        Region ressort = new Region();
        HBox.setHgrow(ressort, Priority.ALWAYS);
        HBox entete = new HBox(10, nom, ressort, compteurLibres);
        entete.setAlignment(Pos.CENTER_LEFT);

        fondBarre.setArcWidth(8);
        fondBarre.setArcHeight(8);
        barreOccupation.setArcWidth(8);
        barreOccupation.setArcHeight(8);
        StackPane barre = new StackPane(fondBarre, barreOccupation);
        StackPane.setAlignment(barreOccupation, Pos.CENTER_LEFT);

        getChildren().addAll(entete, compteurDetail, barre, construireGrille(), construireLegende());
        rafraichir();
    }

    private GridPane construireGrille() {
        GridPane grille = new GridPane();
        grille.setHgap(6);
        grille.setVgap(6);

        for (Parking.EtatPlace place : parking.etatDesPlaces()) {
            Rectangle rect = new Rectangle(TAILLE_PLACE, TAILLE_PLACE * 1.3);
            rect.setArcWidth(10);
            rect.setArcHeight(10);
            rect.setStroke(couleurBordure(place.type()));
            rect.setStrokeWidth(place.type() == TypePlace.STANDARD ? 0 : 2.5);

            Text picto = new Text(pictogramme(place.type()));
            picto.setStyle("-fx-font-size: 14px;");

            StackPane cellule = new StackPane(rect, picto);
            Tooltip tooltip = new Tooltip();
            Tooltip.install(cellule, tooltip);

            rectangles.put(place.id(), rect);
            tooltips.put(place.id(), tooltip);
            grille.add(cellule, place.colonne(), place.rangee());
        }
        return grille;
    }

    private HBox construireLegende() {
        HBox legende = new HBox(14,
                pastille(LIBRE, "Libre"),
                pastille(OCCUPEE, "Occupée"),
                etiquetteLegende(pictogramme(TypePlace.VIP) + " VIP"),
                etiquetteLegende(pictogramme(TypePlace.HANDICAPE) + " PMR"),
                etiquetteLegende(pictogramme(TypePlace.ELECTRIQUE) + " Électrique"));
        legende.setAlignment(Pos.CENTER_LEFT);
        return legende;
    }

    private HBox pastille(Color couleur, String texte) {
        Rectangle carre = new Rectangle(12, 12, couleur);
        carre.setArcWidth(4);
        carre.setArcHeight(4);
        HBox boite = new HBox(6, carre, etiquetteLegende(texte));
        boite.setAlignment(Pos.CENTER_LEFT);
        return boite;
    }

    private Label etiquetteLegende(String texte) {
        Label etiquette = new Label(texte);
        etiquette.getStyleClass().add("legende");
        return etiquette;
    }

    /** Relit l'état du parking et met à jour la grille (fil JavaFX uniquement). */
    public void rafraichir() {
        for (Parking.EtatPlace place : parking.etatDesPlaces()) {
            Rectangle rect = rectangles.get(place.id());
            if (rect == null) {
                continue;
            }
            rect.setFill(place.occupee() ? OCCUPEE : LIBRE);

            Tooltip tooltip = tooltips.get(place.id());
            tooltip.setText("Place " + place.id() + " · " + place.type().getLibelle()
                    + (place.occupee() ? "\nVéhicule : " + place.immatriculation() : "\nLibre"));

            Boolean precedent = derniersEtats.put(place.id(), place.occupee());
            if (precedent != null && precedent != place.occupee()) {
                animerChangement(rect);
            }
        }
        int libres = parking.getNbrPlacesLibres();
        compteurLibres.setText(libres + " libres");
        compteurDetail.setText(parking.getNbrPlacesOccupees() + " / " + parking.getNbrPlaces()
                + " places occupées · " + Math.round(parking.getTauxOccupation() * 100) + " %");
        barreOccupation.setWidth(fondBarre.getWidth() * parking.getTauxOccupation());
        barreOccupation.setFill(parking.getTauxOccupation() >= 0.75 ? OCCUPEE
                : parking.getTauxOccupation() >= 0.5 ? Color.web("#f39c12") : LIBRE);
    }

    private void animerChangement(Rectangle rect) {
        ScaleTransition pulsation = new ScaleTransition(Duration.millis(180), rect);
        pulsation.setFromX(0.7);
        pulsation.setFromY(0.7);
        pulsation.setToX(1.0);
        pulsation.setToY(1.0);
        pulsation.play();
    }

    private static String pictogramme(TypePlace type) {
        return switch (type) {
            case VIP -> "★";
            case HANDICAPE -> "♿";
            case ELECTRIQUE -> "⚡";
            case STANDARD -> "";
        };
    }

    private static Color couleurBordure(TypePlace type) {
        return switch (type) {
            case VIP -> Color.web("#f1c40f");
            case HANDICAPE -> Color.web("#4da3ff");
            case ELECTRIQUE -> Color.web("#1abc9c");
            case STANDARD -> Color.TRANSPARENT;
        };
    }
}
