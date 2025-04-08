package sa4.gestion_parkings;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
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

                // Créer des points interactifs avec animations pour Lyon
                ImageView lyonPoint = createInteractivePoint(pointImage, 810 - 10, 320 - 10, event1 -> {
                    FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
                    fadeOutMap.setFromValue(1.0);
                    fadeOutMap.setToValue(0.0);
                    fadeOutMap.setOnFinished(e2 -> {
                        SimulationParking simulationParking = new SimulationParking();
                        simulationParking.start(primaryStage); // Lancer SimulationParking.java
                    });
                    fadeOutMap.play();
                });

                // Créer des points interactifs avec animations pour Villeurbanne
                ImageView villeurbannePoint = createInteractivePoint(pointImage, 900 - 10, 100 - 10, event1 -> {
                    FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
                    fadeOutMap.setFromValue(1.0);
                    fadeOutMap.setToValue(0.0);
                    fadeOutMap.setOnFinished(e2 -> {
                        SimulationParking2 simulationParking2 = new SimulationParking2();
                        simulationParking2.start(primaryStage); // Lancer SimulationParking2.java
                    });
                    fadeOutMap.play();
                });

                // Ajouter les points interactifs au panneau
                mapPane.getChildren().addAll(lyonPoint, villeurbannePoint);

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
    public void showMap(Stage primaryStage) {
        Pane mapPane = new Pane();

        // Charger l'image de la carte
        Image mapImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/carte_lyon.png");
        ImageView mapImageView = new ImageView(mapImage);
        mapImageView.setFitWidth(1909);
        mapImageView.setFitHeight(1021);

        mapPane.getChildren().add(mapImageView);

        // Charger l'image des points
        Image pointImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/loca1.png");

        // Créer des ImageViews pour les points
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

        // Ajouter les animations au survol pour le point Lyon
        ScaleTransition scaleHoverLyon = new ScaleTransition(Duration.millis(200), lyonPoint);
        scaleHoverLyon.setToX(1.2); // Agrandir légèrement
        scaleHoverLyon.setToY(1.2);

        ScaleTransition scaleNormalLyon = new ScaleTransition(Duration.millis(200), lyonPoint);
        scaleNormalLyon.setToX(1.0); // Revenir à la taille normale
        scaleNormalLyon.setToY(1.0);

        DropShadow shadowLyon = new DropShadow(20, Color.DEEPSKYBLUE);

        lyonPoint.setOnMouseEntered(event -> {
            lyonPoint.setEffect(shadowLyon); // Ajouter une ombre bleue au survol
            scaleHoverLyon.playFromStart(); // Jouer l'animation de zoom
        });

        lyonPoint.setOnMouseExited(event -> {
            lyonPoint.setEffect(null); // Supprimer l'effet d'ombre
            scaleNormalLyon.playFromStart(); // Revenir à la taille normale
        });

        // Ajouter les animations au survol pour le point Villeurbanne
        ScaleTransition scaleHoverVilleurbanne = new ScaleTransition(Duration.millis(200), villeurbannePoint);
        scaleHoverVilleurbanne.setToX(1.2); // Agrandir légèrement
        scaleHoverVilleurbanne.setToY(1.2);

        ScaleTransition scaleNormalVilleurbanne = new ScaleTransition(Duration.millis(200), villeurbannePoint);
        scaleNormalVilleurbanne.setToX(1.0); // Revenir à la taille normale
        scaleNormalVilleurbanne.setToY(1.0);

        DropShadow shadowVilleurbanne = new DropShadow(20, Color.DEEPSKYBLUE);

        villeurbannePoint.setOnMouseEntered(event -> {
            villeurbannePoint.setEffect(shadowVilleurbanne); // Ajouter une ombre bleue au survol
            scaleHoverVilleurbanne.playFromStart(); // Jouer l'animation de zoom
        });

        villeurbannePoint.setOnMouseExited(event -> {
            villeurbannePoint.setEffect(null); // Supprimer l'effet d'ombre
            scaleNormalVilleurbanne.playFromStart(); // Revenir à la taille normale
        });

        mapPane.getChildren().addAll(lyonPoint, villeurbannePoint);

        // Gestion des clics sur les points
        lyonPoint.setOnMouseClicked(event -> {
            FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
            fadeOutMap.setFromValue(1.0);
            fadeOutMap.setToValue(0.0);
            fadeOutMap.setOnFinished(e -> {
                SimulationParking simulationParking = new SimulationParking();
                simulationParking.start(primaryStage); // Lancer SimulationParking.java
            });
            fadeOutMap.play();
        });

        villeurbannePoint.setOnMouseClicked(event -> {
            FadeTransition fadeOutMap = new FadeTransition(Duration.millis(500), mapPane);
            fadeOutMap.setFromValue(1.0);
            fadeOutMap.setToValue(0.0);
            fadeOutMap.setOnFinished(e -> {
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
    }

    private ImageView createInteractivePoint(Image pointImage, double x, double y, javafx.event.EventHandler<javafx.scene.input.MouseEvent> onClick) {
        ImageView point = new ImageView(pointImage);
        point.setFitWidth(90);
        point.setFitHeight(90);

        point.setTranslateX(x);
        point.setTranslateY(y);

        // Ajouter une animation au survol
        ScaleTransition scaleHover = new ScaleTransition(Duration.millis(200), point);
        scaleHover.setToX(1.2); // Agrandir légèrement
        scaleHover.setToY(1.2);

        ScaleTransition scaleNormal = new ScaleTransition(Duration.millis(200), point);
        scaleNormal.setToX(1.0); // Revenir à la taille normale
        scaleNormal.setToY(1.0);

        DropShadow shadow = new DropShadow(20, Color.DEEPSKYBLUE);

        point.setOnMouseEntered(event -> {
            point.setEffect(shadow); // Ajouter une ombre bleue au survol
            scaleHover.playFromStart(); // Jouer l'animation de zoom
        });

        point.setOnMouseExited(event -> {
            point.setEffect(null); // Supprimer l'effet d'ombre
            scaleNormal.playFromStart(); // Jouer l'animation pour revenir à la taille normale
        });

        // Ajouter l'action de clic
        point.setOnMouseClicked(onClick);

        return point;
    }

}
