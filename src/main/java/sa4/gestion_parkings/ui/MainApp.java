package sa4.gestion_parkings.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;
import sa4.gestion_parkings.core.negotiation.NegociationDynamique;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;

import java.net.URL;

/**
 * Point d'entrée de l'application : écran d'accueil, carte interactive des
 * villes puis tableau de bord de simulation. Toutes les ressources sont
 * chargées depuis le classpath, ce qui rend l'application portable.
 */
public class MainApp extends Application {

    private static final double LARGEUR = 1280;
    private static final double HAUTEUR = 800;

    private Stage stage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle("Parkings intelligents");
        afficherAccueil();
        stage.show();
    }

    // ------------------------------------------------------------------
    // Écran d'accueil
    // ------------------------------------------------------------------

    private void afficherAccueil() {
        StackPane racine = new StackPane();

        ImageView fond = chargerImage("/data/parking-modified.jpg");
        if (fond != null) {
            fond.setPreserveRatio(false);
            racine.getChildren().add(fond);
        }

        Label titre = new Label("Parkings intelligents");
        titre.getStyleClass().add("titre-application");
        Label sousTitre = new Label("Simulation d'allocation de places et de négociation tarifaire");
        sousTitre.getStyleClass().add("sous-titre");

        Button demarrer = new Button("Entrer");
        demarrer.getStyleClass().add("bouton-principal");
        demarrer.setStyle("-fx-font-size: 18px; -fx-padding: 12 48 12 48;");
        demarrer.setOnAction(e -> transitionVers(this::afficherCarte));
        ajouterPulsation(demarrer);

        VBox contenu = new VBox(14, titre, sousTitre, demarrer);
        contenu.setAlignment(Pos.CENTER);
        contenu.setStyle("-fx-background-color: rgba(16, 22, 31, 0.75); -fx-padding: 40; "
                + "-fx-background-radius: 16; -fx-max-width: 620px; -fx-max-height: 240px;");
        racine.getChildren().add(contenu);

        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(racine, LARGEUR, HAUTEUR);
            stage.setScene(scene);
        } else {
            scene.setRoot(racine);
        }
        scene.getStylesheets().add(SimulationView.feuilleDeStyle());

        if (fond != null) {
            fond.fitWidthProperty().bind(scene.widthProperty());
            fond.fitHeightProperty().bind(scene.heightProperty());
        }
    }

    // ------------------------------------------------------------------
    // Carte interactive
    // ------------------------------------------------------------------

    private void afficherCarte() {
        Pane carte = new Pane();
        carte.setStyle("-fx-background-color: #10161f;");

        ImageView fond = chargerImage("/data/carte_lyon.png");
        if (fond != null) {
            fond.setFitWidth(LARGEUR);
            fond.setFitHeight(HAUTEUR);
            carte.getChildren().add(fond);
        }

        carte.getChildren().add(creerPointVille("Lyon", 530, 250,
                () -> new SimulationView("Lyon", new NegociationStandard(), new NegociationStandard())));
        carte.getChildren().add(creerPointVille("Villeurbanne", 600, 80,
                () -> new SimulationView("Villeurbanne", new NegociationDynamique(), new NegociationDynamique())));

        Label consigne = new Label("Choisissez une ville pour superviser ses parkings");
        consigne.getStyleClass().add("etiquette-statut");
        consigne.setLayoutX(20);
        consigne.setLayoutY(20);
        carte.getChildren().add(consigne);

        stage.getScene().setRoot(carte);
        apparaitre(carte);
    }

    private Pane creerPointVille(String nom, double x, double y,
                                 java.util.function.Supplier<SimulationView> fabrique) {
        ImageView pointImage = chargerImage("/data/loca1.png");
        Pane point;
        if (pointImage != null) {
            pointImage.setFitWidth(72);
            pointImage.setFitHeight(72);
            point = new StackPane(pointImage);
        } else {
            point = new StackPane(new Label("📍"));
        }

        Label etiquette = new Label(nom);
        etiquette.setStyle("-fx-text-fill: #10161f; -fx-font-weight: bold; -fx-font-size: 14px; "
                + "-fx-background-color: rgba(255,255,255,0.85); -fx-padding: 2 8 2 8; "
                + "-fx-background-radius: 6;");
        etiquette.setLayoutX(x - 8);
        etiquette.setLayoutY(y + 74);

        point.setLayoutX(x);
        point.setLayoutY(y);
        point.setCursor(javafx.scene.Cursor.HAND);
        ajouterSurbrillance(point);
        point.setOnMouseClicked(e -> transitionVers(() ->
                fabrique.get().afficher(stage, this::afficherCarte)));

        Pane conteneur = new Pane(point, etiquette);
        return conteneur;
    }

    // ------------------------------------------------------------------
    // Aides visuelles
    // ------------------------------------------------------------------

    private ImageView chargerImage(String cheminRessource) {
        URL url = MainApp.class.getResource(cheminRessource);
        if (url == null) {
            System.err.println("Ressource introuvable : " + cheminRessource);
            return null;
        }
        return new ImageView(new Image(url.toExternalForm()));
    }

    private void transitionVers(Runnable suite) {
        FadeTransition fondu = new FadeTransition(Duration.millis(350), stage.getScene().getRoot());
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        fondu.setOnFinished(e -> suite.run());
        fondu.play();
    }

    private void apparaitre(Pane racine) {
        FadeTransition fondu = new FadeTransition(Duration.millis(350), racine);
        fondu.setFromValue(0.0);
        fondu.setToValue(1.0);
        fondu.play();
    }

    private void ajouterPulsation(Button bouton) {
        ScaleTransition pulsation = new ScaleTransition(Duration.seconds(1), bouton);
        pulsation.setFromX(1.0);
        pulsation.setFromY(1.0);
        pulsation.setToX(1.05);
        pulsation.setToY(1.05);
        pulsation.setAutoReverse(true);
        pulsation.setCycleCount(javafx.animation.Animation.INDEFINITE);
        pulsation.play();
    }

    private void ajouterSurbrillance(Pane noeud) {
        ScaleTransition agrandir = new ScaleTransition(Duration.millis(180), noeud);
        agrandir.setToX(1.2);
        agrandir.setToY(1.2);
        ScaleTransition normal = new ScaleTransition(Duration.millis(180), noeud);
        normal.setToX(1.0);
        normal.setToY(1.0);
        noeud.setOnMouseEntered(e -> {
            noeud.setEffect(new DropShadow(24, Color.DEEPSKYBLUE));
            agrandir.playFromStart();
        });
        noeud.setOnMouseExited(e -> {
            noeud.setEffect(null);
            normal.playFromStart();
        });
    }
}
