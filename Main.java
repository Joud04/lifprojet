package sa4.gestion_parkings;

import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Main extends Application {
    private StackPane root;
    private ImageView startImageView;
    private ImageView mercedesImageView;
    private Stage primaryStage;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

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
        DropShadow shadow = new DropShadow(20, javafx.scene.paint.Color.BLACK);
        startImageView.setEffect(shadow);

        // Animation de pulsation douce
        javafx.animation.ScaleTransition pulse = new javafx.animation.ScaleTransition(Duration.seconds(1), startImageView);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.05);
        pulse.setToY(1.05);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(javafx.animation.Animation.INDEFINITE);
        pulse.play();

        // Ajouter les images au StackPane
        root.getChildren().addAll(mercedesImageView, startImageView);

        // Créer la scène principale
        Scene scene = new Scene(root, 1909, 1021);
        mercedesImageView.fitWidthProperty().bind(scene.widthProperty());
        mercedesImageView.fitHeightProperty().bind(scene.heightProperty());

        primaryStage.setTitle("Système de Parking");
        primaryStage.setScene(scene);
        primaryStage.show();

        // Transition de fondu vers la carte
        startImageView.setOnMouseClicked(event -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(500), root);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);
            fadeOut.setOnFinished(e -> {
                // Charger la carte interactive
                Pane mapPane = new Pane();
                Image mapImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/carte_lyon.png");
                ImageView mapImageView = new ImageView(mapImage);
                mapImageView.setFitWidth(1909);
                mapImageView.setFitHeight(1021);
                mapPane.getChildren().add(mapImageView);

                // Charger l'image des points
                Image pointImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/loca1.png");

                // Créer des ImageView pour les points
                ImageView lyonPoint = new ImageView(pointImage);
                lyonPoint.setFitWidth(90);
                lyonPoint.setFitHeight(90);
                lyonPoint.setTranslateX(810 - 10); // Ajuster la position pour centrer
                lyonPoint.setTranslateY(320 - 10);

                ImageView villeurbannePoint = new ImageView(pointImage);
                villeurbannePoint.setFitWidth(90);
                villeurbannePoint.setFitHeight(90);
                villeurbannePoint.setTranslateX(900 - 10); // Ajuster la position pour centrer
                villeurbannePoint.setTranslateY(100 - 10);

                // Ajouter les points dans le panneau
                mapPane.getChildren().addAll(lyonPoint, villeurbannePoint);

                // Gestion des clics sur les points
                lyonPoint.setOnMouseClicked(event1 -> {
                    FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
                    fadeOutMap.setFromValue(1.0);
                    fadeOutMap.setToValue(0.0);
                    fadeOutMap.setOnFinished(e2 -> {
                        SimulationParking simulationParking = new SimulationParking();
                        simulationParking.start(primaryStage); // Lancer SimulationParking.java
                    });
                    fadeOutMap.play();
                });

                villeurbannePoint.setOnMouseClicked(event1 -> {
                    FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
                    fadeOutMap.setFromValue(1.0);
                    fadeOutMap.setToValue(0.0);
                    fadeOutMap.setOnFinished(e2 -> {
                        SimulationParking2 simulationParking2 = new SimulationParking2();
                        simulationParking2.start(primaryStage); // Lancer SimulationParking2.java
                    });
                    fadeOutMap.play();
                });

                Scene sceneMap = primaryStage.getScene();
                sceneMap.setRoot(mapPane);

                FadeTransition fadeInMap = new FadeTransition(Duration.millis(500), mapPane);
                fadeInMap.setFromValue(0.0);
                fadeInMap.setToValue(1.0);
                fadeInMap.play();
            });
            fadeOut.play();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
