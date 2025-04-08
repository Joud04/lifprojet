package sa4.gestion_parkings;

import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.control.Button;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Modality;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.Button;
import javafx.animation.ScaleTransition;
import javafx.scene.effect.DropShadow;
import javafx.util.Duration;
import javafx.scene.paint.Color;


public class SimulationParking extends Application {
    private static final Logger LOGGER = Logger.getLogger(SimulationParking.class.getName());

    private static final int WIDTH = 1909;
    private static final int HEIGHT = 1021;
    public static final int PARKING_ROWS = 10;
    public static final int PARKING_COLS = 10;
    public static final int SLOT_WIDTH = 55;
    public static final int SLOT_HEIGHT = 76;
    public static final int SLOT_MARGIN = 20;
    private static final int ROAD_WIDTH = 100;
    private static final int PARKING_START_X = 30;
    private static final int PARKING_START_Y = 30;
    private static final int DELAY_BETWEEN_CARS = 1000; // 1 secondes
    private static final String VEHICULES_FILE = "src/main/resources/data/vehicules.txt";

    private Pane root;
    private Canvas canvas;
    private List<Car> cars;
    private List<Parking> parkings;
    private List<Slot> slots = new ArrayList<>();
    private int slotIndex = 0;
    private static XYChart.Series<String, Number> seriesP1;
    private static XYChart.Series<String, Number> seriesP2;
    private double speedMultiplier = 1.0; // Multiplicateur de vitesse (1x par défaut)



    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        root = new Pane();
        canvas = new Canvas(WIDTH, HEIGHT);
        root.getChildren().add(canvas);

        initializeSeries();

        // Ajouter le bouton "Négociations"
        Button popupButton = createPopupButton();
        root.getChildren().add(popupButton);

        // Ajouter le bouton "Accélérer" et le label de vitesse
        Label speedLabel = new Label("(x1.0)"); // Label initial
        Button accelerateButton = createAccelerateButton(speedLabel);
        root.getChildren().add(accelerateButton);

        // Ajouter le bouton "Ralentir"
        Button slowDownButton = createSlowDownButton(speedLabel);
        root.getChildren().add(slowDownButton);

        root.getChildren().add(speedLabel);


        // Positionner le label à côté des boutons
        speedLabel.setLayoutX(250); // Position légèrement à droite des boutons
        speedLabel.setLayoutY(HEIGHT - 40); // Aligné verticalement avec les boutons

        // Ajouter le bouton "Retour"
        Button returnButton = createReturnButton(primaryStage);
        root.getChildren().add(returnButton);

        cars = new ArrayList<>();
        parkings = new ArrayList<>();

        // Initialiser les parkings
        Parking p1 = new Parking("P1", PARKING_ROWS * PARKING_COLS, 100, 100, null, null, 1, 0.7);
        Parking p2 = new Parking("P2", PARKING_ROWS * PARKING_COLS, 800, 100, null, null, 1, 0.3);

        parkings.add(p1);
        parkings.add(p2);

        drawParkingLayout();
        generateCars();

        Scene scene = new Scene(root);
        primaryStage.setTitle("Simulation de Parking");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void initializeSeries() {
        seriesP1 = new XYChart.Series<>();
        seriesP1.setName("Parking P1");

        seriesP2 = new XYChart.Series<>();
        seriesP2.setName("Parking P2");
    }

    private void resizeCanvas() {
        canvas.setWidth(root.getWidth());
        canvas.setHeight(root.getHeight());
        drawParkingLayout();  // Redessiner le parking pour s'adapter à la nouvelle taille
        updateCarPositions(); // Mettre à jour les voitures
    }
    /**
     * Crée le bouton pour ouvrir la fenêtre popup.
     */
    private Button createPopupButton() {
        Image buttonImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/button.png");
        ImageView buttonImageView = new ImageView(buttonImage);
        buttonImageView.setFitWidth(100); // Taille du bouton
        buttonImageView.setFitHeight(50);

        Button popupButton = new Button("", buttonImageView);
        popupButton.setStyle("-fx-background-color: transparent;"); // Bouton transparent

        // Positionner le bouton en bas à droite
        popupButton.setLayoutX(WIDTH - 120); // Décalage depuis la droite
        popupButton.setLayoutY(HEIGHT - 55); // Décalage depuis le bas

        // Ajouter l'animation au survol
        addHoverAnimation(popupButton);

        popupButton.setOnAction(event -> showPopupWindow());
        return popupButton;
    }


    /**
     * Affiche une fenêtre popup avec les négociations et un graphe.
     */
    private void showPopupWindow() {
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.setTitle("Négociations et taux d'occupation");

        Pane popupRoot = new Pane();

        // Ajouter un texte descriptif
        javafx.scene.control.Label label = new javafx.scene.control.Label("Taux d'occupation des parkings :");
        label.setLayoutX(20);
        label.setLayoutY(20);

        // Ajouter un graphique en courbe
        LineChart<String, Number> lineChart = createLineChart();
        lineChart.setLayoutX(20);
        lineChart.setLayoutY(50);

        popupRoot.getChildren().addAll(label, lineChart);

        Scene popupScene = new Scene(popupRoot, 600, 450);
        popupStage.setScene(popupScene);
        popupStage.show();
    }

    /**
     * Crée un graphique en courbe représentant les taux d'occupation des parkings.
     */
    /**
     * Crée un graphique en courbe représentant les taux d'occupation des parkings.
     */
    private LineChart<String, Number> createLineChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Temps réel (HH:mm:ss)");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Taux d'occupation (%)");

        LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setTitle("Évolution des taux d'occupation");

        // Ajouter les séries au graphique
        lineChart.getData().addAll(seriesP1, seriesP2);

        return lineChart;
    }


    public static void updateLineChart(Parking parking) {
        if (parking == null) return;

        double tauxOccupation = parking.getNbrPlacesOccupees() / (double) parking.getNbrPlaces() * 100;

        // Formatage de l'heure actuelle
        String formattedTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));

        if ("P1".equals(parking.getNom())) {
            seriesP1.getData().add(new XYChart.Data<>(formattedTime, tauxOccupation));
        } else if ("P2".equals(parking.getNom())) {
            seriesP2.getData().add(new XYChart.Data<>(formattedTime, tauxOccupation));
        }
    }



    /**
     * Crée le bouton "Accélérer".
     */
    private Button createAccelerateButton(Label speedLabel) {
        Image buttonImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/accélérer.png");
        ImageView buttonImageView = new ImageView(buttonImage);
        buttonImageView.setFitWidth(100); // Taille du bouton
        buttonImageView.setFitHeight(50);

        Button accelerateButton = new Button("", buttonImageView);
        accelerateButton.setStyle("-fx-background-color: transparent;"); // Bouton transparent

        accelerateButton.setLayoutX(20);
        accelerateButton.setLayoutY(HEIGHT - 55);

        accelerateButton.setOnAction(event -> {
            speedMultiplier *= 2; // Doubler la vitesse

            if (speedMultiplier > 64) { // Limiter la vitesse maximale à x32
                speedMultiplier = 64;
            }

            speedLabel.setText("x" + String.format("%.1f", speedMultiplier)); // Mettre à jour l'affichage de la vitesse

            LOGGER.info("Vitesse de la simulation multipliée par " + speedMultiplier + ".");

            updateCarSpeeds(); // Mettre à jour les vitesses des voitures en cours d'animation
        });


        addHoverAnimation(accelerateButton); // Ajouter l'animation au survol

        return accelerateButton;
    }
    private Button createSlowDownButton(Label speedLabel) {
        // Charger l'image du bouton
        Image buttonImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/ralentir.png");
        ImageView buttonImageView = new ImageView(buttonImage);
        buttonImageView.setFitWidth(100); // Taille du bouton
        buttonImageView.setFitHeight(50);

        // Créer le bouton avec l'image
        Button slowDownButton = new Button("", buttonImageView);
        slowDownButton.setStyle("-fx-background-color: transparent;"); // Bouton transparent
        slowDownButton.setLayoutX(140); // Positionner à côté du bouton "Accélérer"
        slowDownButton.setLayoutY(HEIGHT - 55);

        // Gestionnaire pour diminuer la vitesse
        slowDownButton.setOnAction(event -> {
            speedMultiplier /= 2; // Diviser la vitesse par 2
            if (speedMultiplier < 1) { // Limiter la vitesse minimale à x1
                speedMultiplier = 1;
            }
            speedLabel.setText("x" + String.format("%.1f", speedMultiplier)); // Mettre à jour l'affichage de la vitesse
            LOGGER.info("Vitesse de la simulation divisée par 2 : " + speedMultiplier + ".");
            updateCarSpeeds(); // Mettre à jour les vitesses des voitures en cours d'animation
        });

        addHoverAnimation(slowDownButton); // Ajouter l'animation au survol
        return slowDownButton;
    }

    private Button createReturnButton(Stage primaryStage) {
        // Charger l'image du bouton "Retour"
        Image returnImage = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/return.png");
        ImageView returnImageView = new ImageView(returnImage);
        returnImageView.setFitWidth(100); // Largeur du bouton
        returnImageView.setFitHeight(50); // Hauteur du bouton

        // Créer le bouton avec l'image
        Button returnButton = new Button("", returnImageView);
        returnButton.setStyle("-fx-background-color: transparent;"); // Bouton transparent

        // Positionner le bouton à gauche du bouton "Négociation"
        returnButton.setLayoutX(WIDTH - 240); // Décalage horizontal (à gauche de "Négociation")
        returnButton.setLayoutY(HEIGHT - 55); // Aligné verticalement avec "Négociation"

        // Ajouter l'animation au survol
        addHoverAnimation(returnButton);

        // Définir l'action pour retourner à la carte interactive
        returnButton.setOnAction(event -> {
            try {
                Main mainApp = new Main();
                mainApp.showMap(primaryStage); // Appeler la méthode pour afficher la carte interactive
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        return returnButton;
    }


    private void addHoverAnimation(Button button) {
        // Effet d'ombre initial
        DropShadow shadow = new DropShadow(20, Color.BLACK);
        button.setEffect(shadow);

        // Animation de pulsation douce au survol
        ScaleTransition scaleHover = new ScaleTransition(Duration.millis(200), button);
        scaleHover.setToX(1.1); // Agrandir légèrement
        scaleHover.setToY(1.1);

        ScaleTransition scaleNormal = new ScaleTransition(Duration.millis(200), button);
        scaleNormal.setToX(1.0); // Revenir à la taille normale
        scaleNormal.setToY(1.0);

        button.setOnMouseEntered(event -> {
            button.setEffect(new DropShadow(30, Color.DEEPSKYBLUE)); // Ombre bleue au survol
            scaleHover.playFromStart();
        });

        button.setOnMouseExited(event -> {
            button.setEffect(shadow); // Revenir à l'ombre noire initiale
            scaleNormal.playFromStart();
        });
    }

    private synchronized void drawParkingLayout() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double widthFactor = canvas.getWidth() / (double) WIDTH;
        double heightFactor = canvas.getHeight() / (double) HEIGHT;
        // Charger l'image de fond
        Image parkingBackground = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/parking_background.png");
        // Fond du parking

        gc.drawImage(parkingBackground, 0, 0, canvas.getWidth(), canvas.getHeight());

        // Dessiner les routes
        drawRoads(gc, widthFactor, heightFactor);

        // Dessiner les slots
        for (int p = 0; p < 2; p++) {
            int startX = (p == 0) ? PARKING_START_X : WIDTH - PARKING_START_X - (PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN));
            int startY = PARKING_START_Y;

            for (int row = 0; row < PARKING_ROWS; row++) {
                for (int col = 0; col < PARKING_COLS; col++) {
                    // Ignorer la ligne centrale où se trouve la route horizontale
                    if (row == PARKING_ROWS / 2) {
                        continue;
                    }

                    double x = startX + col * (SLOT_WIDTH + SLOT_MARGIN);
                    double y = startY + row * (SLOT_HEIGHT + SLOT_MARGIN);

                    // Dessiner le slot avec bordures et marquages
                    gc.setFill(Color.TRANSPARENT);
                    gc.fillRect(x * widthFactor, y * heightFactor, SLOT_WIDTH * widthFactor, SLOT_HEIGHT * heightFactor);


                    // Ajouter le slot à la liste
                    String parkingName = (p == 0) ? "P1" : "P2";
                    Slot slot = new Slot(slotIndex++, x, y, parkingName);
                    slots.add(slot);

                    // Ajouter les bordures blanches pour délimiter chaque slot
                    gc.setStroke(Color.WHITE);
                    gc.setLineWidth(4.0 * Math.min(widthFactor, heightFactor));

                    // Ligne verticale gauche
                    gc.strokeLine(
                            x * widthFactor,
                            y * heightFactor,
                            x * widthFactor,
                            (y + SLOT_HEIGHT) * heightFactor
                    );

                    // Ligne verticale droite
                    gc.strokeLine(
                            (x + SLOT_WIDTH) * widthFactor,
                            y * heightFactor,
                            (x + SLOT_WIDTH) * widthFactor,
                            (y + SLOT_HEIGHT) * heightFactor
                    );

                    // Pied du "T" inversé à gauche
                    double footLength = SLOT_WIDTH / 5.0; // Longueur du pied du "T"
                    gc.strokeLine(
                            x * widthFactor - footLength / 2.0,
                            (y + SLOT_HEIGHT) * heightFactor,
                            x * widthFactor + footLength / 2.0,
                            (y + SLOT_HEIGHT) * heightFactor
                    );

                    // Pied du "T" inversé à droite
                    gc.strokeLine(
                            (x + SLOT_WIDTH - footLength / 2.0) * widthFactor,
                            (y + SLOT_HEIGHT) * heightFactor,
                            (x + SLOT_WIDTH + footLength / 2.0) * widthFactor,
                            (y + SLOT_HEIGHT) * heightFactor
                    );
// Ligne horizontale en haut du slot
                    gc.strokeLine(
                            x * widthFactor,
                            y * heightFactor,
                            (x + SLOT_WIDTH) * widthFactor,
                            y * heightFactor
                    );


                }
            }

        }
    }


    private void drawRoads(GraphicsContext gc, double widthFactor, double heightFactor) {
        gc.setFill(Color.BLACK);

        // Route centrale verticale
        gc.fillRect((WIDTH / 2.0 - ROAD_WIDTH / 2.0) * widthFactor, 0, ROAD_WIDTH * widthFactor, canvas.getHeight());

        double roadY = PARKING_START_Y + (PARKING_ROWS / 2.0) * (SLOT_HEIGHT + SLOT_MARGIN) - 11; // Décalage positif


        // Route horizontale pour P1 et P2 (étendue sur toute la largeur entre les parkings)
        gc.fillRect(0, roadY * heightFactor, canvas.getWidth(), ROAD_WIDTH * heightFactor);

// Marquages blancs sur la route verticale (une seule ligne discontinue au centre)
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(4 * Math.min(widthFactor, heightFactor));
        for (double y = 0; y < canvas.getHeight(); y += 40) {
            double centerX = WIDTH / 2.0 * widthFactor; // Position centrale de la route verticale
            gc.strokeLine(centerX, y, centerX, y + 20); // Ligne discontinue au centre
        }

        // Marquages blancs sur la route horizontale (discontinus)
        for (double x = 0; x < canvas.getWidth(); x += 40) {
            gc.strokeLine(x, roadY * heightFactor + ROAD_WIDTH / 2.0 - 2,
                    x + 20, roadY * heightFactor + ROAD_WIDTH / 2.0 - 2);
        }
    }

    private void generateCars() {
        List<Vehicule> vehicules = loadVehicules(); // Charger les véhicules depuis le fichier

        new Thread(() -> {
            for (Vehicule vehicule : vehicules) {
                try {
                    double startX = WIDTH / 2.0 - ROAD_WIDTH / 2.0 + 25;
                    double startY = HEIGHT - 50;

                    Car car = new Car(startX, startY, vehicule.getRegistration(), "voiture", vehicule.isAbonne(), vehicule.getPrixPropose());
                    cars.add(car);

                    javafx.application.Platform.runLater(() -> root.getChildren().add(car.getImageView()));

                    // Animation initiale vers le centre de la route
                    car.driveTo(startX, HEIGHT / 2.0, speedMultiplier);
                    Thread.sleep((long) (2000 / speedMultiplier)); // Temps pour atteindre le centre

                    Parking assignedParking = NegociationManager.trouverParking(vehicule, parkings, speedMultiplier);
                    if (assignedParking != null) {
                        LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se dirige vers le parking " + assignedParking.getNom());

                        boolean turnLeft = assignedParking.getNom().equals("P1");
                        Slot slot = getNextAvailableSlot(assignedParking);

                        if (slot != null) {
                            double[][] path = createPathToSlot(assignedParking, slot, turnLeft);
                            car.driveThroughPath(path, turnLeft, speedMultiplier); // Suivre le chemin avec rotation et vitesse ajustée
                            slot.setOccupied(true); // Marquer la place comme occupée
                            assignedParking.stationner(vehicule); // Stationner le véhicule
                        } else {
                            LOGGER.warning("❌ Aucun slot disponible pour " + vehicule.getRegistration() + ". Il quitte.");
                            car.driveTo(WIDTH / 2.0 - ROAD_WIDTH / 2.0, -100, speedMultiplier); // Quitter par le haut
                        }
                    } else {
                        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne trouve pas de place ou négociation échouée.");
                        car.driveTo(WIDTH / 2.0 - ROAD_WIDTH / 2.0, -100, speedMultiplier); // Quitter par le haut
                    }

                    Thread.sleep(1000); // Délai avant l'apparition du prochain véhicule

                } catch (InterruptedException e) {
                    LOGGER.warning("Erreur lors de l'entrée des véhicules : " + e.getMessage());
                }
            }
        }).start();
    }
    private double[][] createPathToSlot(Parking parking, Slot slot, boolean turnLeft) {
        double entryX = turnLeft ? WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50 : WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 50;
        double entryY = HEIGHT / 2.0;
        double aisleX = slot.getX(); // Position horizontale de l'allée
        double aisleY = entryY; // Position verticale de l'allée

        return new double[][]{
                {entryX, entryY}, // Entrée du parking depuis la route centrale
                {aisleX, aisleY}, // Allée correspondant à la colonne du slot
                {slot.getX(), slot.getY()} // Position finale du slot
        };
    }

    private Slot getNextAvailableSlot(Parking parking) {
        if (parking == null) {
            LOGGER.warning("Le parking fourni est null !");
            return null;
        }

        List<Slot> availableSlots = new ArrayList<>();
        for (Slot slot : slots) {
            if (slot != null && !slot.isOccupied() && slot.getParkingName().equals(parking.getNom())) {
                availableSlots.add(slot);
            }
        }

        if (availableSlots.isEmpty()) {
            LOGGER.warning("Aucun emplacement disponible trouvé pour le parking " + parking.getNom());
            return null;
        }

        Random random = new Random();
        return availableSlots.get(random.nextInt(availableSlots.size()));
    }


    private List<Vehicule> loadVehicules() {
        List<Vehicule> vehicules = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(VEHICULES_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length == 4) {
                    String immatriculation = parts[0];
                    boolean abonne = Boolean.parseBoolean(parts[2]);
                    double prixPropose = Double.parseDouble(parts[3]);

                    vehicules.add(new Vehicule(immatriculation, abonne, prixPropose, null));
                } else {
                    LOGGER.warning("Ligne mal formée ignorée : " + line);
                }
            }
        } catch (IOException e) {
            LOGGER.severe("Erreur lors de la lecture du fichier : " + e.getMessage());
        }
        return vehicules;
    }

    private Parking assignParking(Vehicule vehicule) {
        // On modifie ici pour limiter l'attribution à seulement p1 et p2
        for (Parking parking : parkings) {
            if (NegociationManager.negocier(vehicule, parking, parking)) {
                return parking;  // Retourne le parking assigné
            }
        }
        return null;  // Aucun parking trouvé
    }

    private void updateCarPositions() {
        double widthFactor = canvas.getWidth() / (double) WIDTH;
        double heightFactor = canvas.getHeight() / (double) HEIGHT;

        for (Car car : cars) {
            double newX = car.getOriginalX() * widthFactor;
            double newY = car.getOriginalY() * heightFactor;
            car.updatePosition(newX, newY, widthFactor, heightFactor);
        }
    }
    private void updateCarSpeeds() {
        for (Car car : cars) {
            car.setAnimationSpeed(speedMultiplier); // Appliquer le nouveau multiplicateur de vitesse
        }
    }



}
