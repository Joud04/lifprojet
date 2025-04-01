package sa4.gestion_parkings;

import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Main extends Application {
    private StackPane root;
    private ImageView startImageView;
    private ImageView mercedesImageView;

    @Override
    public void start(Stage primaryStage) {
        root = new StackPane();

        // Charger l'image de fond
        Image mercedesImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/parking-modified.jpg");
        mercedesImageView = new ImageView(mercedesImage);
        mercedesImageView.setPreserveRatio(false);
        mercedesImageView.setSmooth(true);

        // Charger l'image du bouton Start
        Image startImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/start.png");
        startImageView = new ImageView(startImage);
        startImageView.setPreserveRatio(true);
        startImageView.setFitWidth(300);
        startImageView.setFitHeight(250);

        // Centrer le bouton Start en bas
        StackPane.setAlignment(startImageView, Pos.BOTTOM_CENTER);
        StackPane.setMargin(startImageView, new javafx.geometry.Insets(0, 0, 30, 0));

        // Effet d'ombre initial
        DropShadow shadow = new DropShadow(20, Color.BLACK);
        startImageView.setEffect(shadow);

        // Animation de pulsation douce
        ScaleTransition pulse = new ScaleTransition(Duration.seconds(1), startImageView);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.05);
        pulse.setToY(1.05);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();

        // Effet d'agrandissement au survol
        ScaleTransition scaleHover = new ScaleTransition(Duration.millis(200), startImageView);
        scaleHover.setToX(1.15);
        scaleHover.setToY(1.15);

        ScaleTransition scaleNormal = new ScaleTransition(Duration.millis(200), startImageView);
        scaleNormal.setToX(1.0);
        scaleNormal.setToY(1.0);

        startImageView.setOnMouseEntered(event -> {
            startImageView.setEffect(new DropShadow(30, Color.DEEPSKYBLUE));
            scaleHover.playFromStart();
        });

        startImageView.setOnMouseExited(event -> {
            startImageView.setEffect(shadow);
            scaleNormal.playFromStart();
        });

        // Effet de rebond au clic
        ScaleTransition scaleClick = new ScaleTransition(Duration.millis(150), startImageView);
        scaleClick.setToX(0.9);
        scaleClick.setToY(0.9);
        scaleClick.setAutoReverse(true);
        scaleClick.setCycleCount(2);

        startImageView.setOnMousePressed(event -> scaleClick.playFromStart());

        // Animation de transition fluide vers la carte interactive
        startImageView.setOnMouseClicked(event -> {
            showMap(primaryStage); // Afficher la carte interactive
        });

        // Ajouter les images au StackPane
        root.getChildren().addAll(mercedesImageView, startImageView);

        // Créer la scène
        Scene scene = new Scene(root, 1909, 1021);
        mercedesImageView.fitWidthProperty().bind(scene.widthProperty());
        mercedesImageView.fitHeightProperty().bind(scene.heightProperty());

        primaryStage.setTitle("Système de Parking");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void showMap(Stage primaryStage) {
        Pane mapPane = new Pane();

        // Charger l'image de la carte
        Image mapImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/carte_lyon.png");
        ImageView mapImageView = new ImageView(mapImage);

        // Ajuster la taille de la carte à 1909x1021
        mapImageView.setFitWidth(1909);
        mapImageView.setFitHeight(1021);

        // Ajouter l'image dans le panneau
        mapPane.getChildren().add(mapImageView);

        // Ajouter les points rouges interactifs (Cercle rouge)
        Circle lyonPoint = new Circle(960, 520, 10, Color.RED); // Coordonnées approximatives pour le cœur de Lyon
        Circle villeurbannePoint = new Circle(910, 150, 10, Color.RED); // Coordonnées approximatives pour Villeurbanne

        // Gestion des clics sur les points rouges
        lyonPoint.setOnMouseClicked(event -> {
            SimulationParking simulationParking = new SimulationParking();
            simulationParking.start(primaryStage); // Lancer SimulationParking.java
        });

        villeurbannePoint.setOnMouseClicked(event -> {
            SimulationParking2 simulationParking2 = new SimulationParking2();
            simulationParking2.start(primaryStage); // Lancer SimulationParking2.java
        });

        // Ajouter les points dans le panneau
        mapPane.getChildren().addAll(lyonPoint, villeurbannePoint);

        Scene mapScene = new Scene(mapPane, 1909, 1021);

        primaryStage.setScene(mapScene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
