package sa4.gestion_parkings.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Interpolator;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.negotiation.NegociationDynamique;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;

import java.util.Locale;

/**
 * Point d'entrée : écran d'accueil « hub » avec cartes de sélection des sites,
 * métriques en direct et transition en fondu vers le plateau de supervision.
 * Les instances de supervision sont persistantes : revenir à l'accueil ne
 * réinitialise pas l'état des parkings.
 */
public class MainApp extends Application {

    private Stage stage;
    private SimulationView vueLyon;
    private SimulationView vueVilleurbanne;
    private sa4.gestion_parkings.ui3d.Parking3DView vue3d;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        vueLyon = new SimulationView("Lyon", new NegociationStandard());
        vueVilleurbanne = new SimulationView("Villeurbanne", new NegociationDynamique());
        vue3d = new sa4.gestion_parkings.ui3d.Parking3DView();

        stage.setTitle("Parkings intelligents");
        afficherAccueil(false);
        stage.show();
    }

    // ------------------------------------------------------------------
    // Écran d'accueil
    // ------------------------------------------------------------------

    private void afficherAccueil(boolean enFondu) {
        BorderPane racine = new BorderPane();

        // ---- Header hero ----
        Label badgeVersion = new Label("Système Autonome v2.4 · Temps réel");
        badgeVersion.getStyleClass().addAll("badge", "badge-version");

        Label titre = new Label("Parkings intelligents");
        titre.getStyleClass().add("titre-application");

        Label sousTitre = new Label(
                "Supervision en direct, allocation optimisée des places et négociation tarifaire autonome");
        sousTitre.getStyleClass().add("sous-titre");

        VBox hero = new VBox(10, badgeVersion, titre, sousTitre);
        hero.setAlignment(Pos.CENTER);
        hero.setPadding(new Insets(48, 20, 24, 20));

        // ---- Cartes de sélection ----
        HBox cartes = new HBox(28,
                carteSite(vueLyon, "Tarification Standard", "badge-bleu"),
                carteSite(vueVilleurbanne, "Tarification Dynamique IA", "badge-vert"),
                carteCommand3D());
        cartes.setAlignment(Pos.CENTER);
        cartes.setPadding(new Insets(10));

        Label pied = new Label("Sélectionnez un site pour lancer la supervision temps réel");
        pied.getStyleClass().add("kpi-libelle");
        VBox bas = new VBox(pied);
        bas.setAlignment(Pos.CENTER);
        bas.setPadding(new Insets(16));

        racine.setTop(hero);
        racine.setCenter(cartes);
        racine.setBottom(bas);

        installerRacine(racine, enFondu);
    }

    /** Carte interactive d'un site : métriques en direct + entrée en supervision. */
    private VBox carteSite(SimulationView vue, String strategie, String styleBadge) {
        Parking parking = vue.getParking();
        int libres = parking.getNbrPlacesLibres();
        double taux = parking.getTauxOccupation();

        // Titre + badge de stratégie (pastille lumineuse)
        Label nom = new Label(parking.getNom());
        nom.getStyleClass().add("carte-ville-titre");

        Circle pastille = new Circle(4, Color.web(styleBadge.equals("badge-vert") ? "#10B981" : "#3B82F6"));
        pastille.setEffect(new javafx.scene.effect.DropShadow(6,
                (Color) pastille.getFill()));
        Label badge = new Label(strategie);
        badge.getStyleClass().addAll("badge", styleBadge);
        HBox ligneBadge = new HBox(8, pastille, badge);
        ligneBadge.setAlignment(Pos.CENTER_LEFT);

        // Jauge de capacité animée
        Rectangle fondJauge = new Rectangle(300, 10, Color.web("#0B1322"));
        fondJauge.setArcWidth(10);
        fondJauge.setArcHeight(10);
        Rectangle remplissage = new Rectangle(0, 10,
                Color.web(taux >= 0.75 ? "#EF4444" : taux >= 0.5 ? "#F59E0B" : "#10B981"));
        remplissage.setArcWidth(10);
        remplissage.setArcHeight(10);
        StackPane jauge = new StackPane(fondJauge, remplissage);
        StackPane.setAlignment(remplissage, Pos.CENTER_LEFT);
        Timeline animationJauge = new Timeline(new KeyFrame(Duration.millis(900),
                new KeyValue(remplissage.widthProperty(), 300 * taux, Interpolator.EASE_OUT)));
        animationJauge.play();

        Label capacite = new Label(libres + " places disponibles sur " + parking.getNbrPlaces());
        capacite.getStyleClass().add("compteur-capacite");

        // Métriques
        HBox metriques = new HBox(24,
                metrique(String.format(Locale.FRANCE, "%.2f €/h",
                        parking.getTarification().getTarifHoraireBase()), "Tarif de base"),
                metrique(Math.round(taux * 100) + " %", "Occupation"),
                metrique(String.format(Locale.FRANCE, "%.0f €", parking.getRevenusTotaux()), "Revenus"));

        Button lancer = new Button("Lancer la supervision  ➜");
        lancer.getStyleClass().add("bouton-principal");
        lancer.setMaxWidth(Double.MAX_VALUE);
        lancer.setOnAction(e -> ouvrirSupervision(vue));

        Region ressort = new Region();
        VBox.setVgrow(ressort, Priority.ALWAYS);
        VBox carte = new VBox(14, nom, ligneBadge, jauge, capacite, metriques, ressort, lancer);
        carte.getStyleClass().add("carte-ville");
        carte.setPrefSize(400, 300);
        carte.setOnMouseClicked(e -> ouvrirSupervision(vue));
        installerSurvol(carte);
        return carte;
    }

    /** Carte du viewport 3D « Parking Command 3D » (48 places, moteur natif). */
    private VBox carteCommand3D() {
        Parking parking = vue3d.getParking();

        Label nom = new Label("Parking Command 3D");
        nom.getStyleClass().add("carte-ville-titre");

        Circle pastille = new Circle(4, Color.web("#00F0FF"));
        pastille.setEffect(new javafx.scene.effect.DropShadow(6, (Color) pastille.getFill()));
        Label badge = new Label("Rendu 3D Natif · 48 places");
        badge.getStyleClass().addAll("badge", "badge-bleu");
        HBox ligneBadge = new HBox(8, pastille, badge);
        ligneBadge.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(
                "Viewport 3D temps réel : caméras orbite / poursuite / pilote,\n"
                        + "cycle jour-nuit, super-pouvoirs et inspecteur de véhicule.");
        description.getStyleClass().add("compteur-capacite");

        HBox metriques = new HBox(24,
                metrique(parking.getNbrPlaces() + "", "Places"),
                metrique("3×2×8", "Topologie"),
                metrique("4", "Caméras"));

        Button lancer = new Button("Entrer dans le viewport 3D  ➜");
        lancer.getStyleClass().add("bouton-principal");
        lancer.setMaxWidth(Double.MAX_VALUE);
        lancer.setOnAction(e -> ouvrirCommand3D());

        Region ressort = new Region();
        VBox.setVgrow(ressort, Priority.ALWAYS);
        VBox carte = new VBox(14, nom, ligneBadge, description, metriques, ressort, lancer);
        carte.getStyleClass().add("carte-ville");
        carte.setPrefSize(400, 300);
        carte.setOnMouseClicked(e -> ouvrirCommand3D());
        installerSurvol(carte);
        return carte;
    }

    private void ouvrirCommand3D() {
        FadeTransition sortie = new FadeTransition(Duration.millis(320), stage.getScene().getRoot());
        sortie.setFromValue(1.0);
        sortie.setToValue(0.0);
        sortie.setOnFinished(e -> {
            vue3d = new sa4.gestion_parkings.ui3d.Parking3DView();
            vue3d.afficher(stage, () -> afficherAccueil(true));
            fonduEntrant(stage.getScene().getRoot());
        });
        sortie.play();
    }

    private VBox metrique(String valeur, String libelle) {
        Label haut = new Label(valeur);
        haut.getStyleClass().add("metrique-valeur");
        Label bas = new Label(libelle);
        bas.getStyleClass().add("kpi-libelle");
        return new VBox(2, haut, bas);
    }

    // ------------------------------------------------------------------
    // Navigation avec fondu
    // ------------------------------------------------------------------

    private void ouvrirSupervision(SimulationView vue) {
        FadeTransition sortie = new FadeTransition(Duration.millis(320), stage.getScene().getRoot());
        sortie.setFromValue(1.0);
        sortie.setToValue(0.0);
        sortie.setOnFinished(e -> {
            vue.afficher(stage, () -> afficherAccueil(true));
            fonduEntrant(stage.getScene().getRoot());
        });
        sortie.play();
    }

    private void installerRacine(Parent racine, boolean enFondu) {
        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(racine, 1280, 800);
            stage.setScene(scene);
        } else {
            scene.setRoot(racine);
        }
        if (!scene.getStylesheets().contains(SimulationView.feuilleDeStyle())) {
            scene.getStylesheets().add(SimulationView.feuilleDeStyle());
        }
        if (enFondu) {
            fonduEntrant(racine);
        }
    }

    private void fonduEntrant(javafx.scene.Node racine) {
        racine.setOpacity(0.0);
        FadeTransition entree = new FadeTransition(Duration.millis(320), racine);
        entree.setFromValue(0.0);
        entree.setToValue(1.0);
        entree.play();
    }

    /** Micro-animation d'agrandissement au survol d'une carte. */
    private void installerSurvol(VBox carte) {
        ScaleTransition agrandir = new ScaleTransition(Duration.millis(160), carte);
        agrandir.setToX(1.03);
        agrandir.setToY(1.03);
        ScaleTransition normal = new ScaleTransition(Duration.millis(160), carte);
        normal.setToX(1.0);
        normal.setToY(1.0);
        carte.setOnMouseEntered(e -> agrandir.playFromStart());
        carte.setOnMouseExited(e -> normal.playFromStart());
    }
}
