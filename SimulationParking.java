package sa4.gestion_parkings;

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

public class SimulationParking extends Application {
    private static final Logger LOGGER = Logger.getLogger(SimulationParking.class.getName());

    private static final int WIDTH = 1909;
    private static final int HEIGHT = 1021;
    private static final int PARKING_ROWS = 10; // Augmenté à 10 lignes
    public static final int PARKING_COLS = 8; // Augmenté à 8 colonnes
    public static final int SLOT_WIDTH = 55;
    public static final int SLOT_HEIGHT = 75;
    public static final int SLOT_MARGIN = 10;
    private static final int ROAD_WIDTH = 100;
    private static final int PARKING_START_X = 1;
    private static final int PARKING_START_Y = 1;
    private static final int DELAY_BETWEEN_CARS = 1000; // 2 secondes
    private static final String VEHICULES_FILE = "src/main/resources/data/vehicules.txt";

    private Pane root;
    private Canvas canvas;
    private List<Car> cars;
    private List<Parking> parkings;
    private List<Slot> slots = new ArrayList<>();
    private int slotIndex = 0;
    private static XYChart.Series<String, Number> seriesP1;
    private static XYChart.Series<String, Number> seriesP2;



    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        root = new Pane();
        canvas = new Canvas(WIDTH, HEIGHT);
        root.getChildren().add(canvas);
        // Ajouter le bouton
        Button popupButton = createPopupButton();
        root.getChildren().add(popupButton);
        cars = new ArrayList<>();
        parkings = new ArrayList<>();
        // Initialiser les parkings
        Parking p1 = new Parking("P1", PARKING_ROWS * PARKING_COLS, 100, 100, null, null, 1, 0.7);
        Parking p2 = new Parking("P2", PARKING_ROWS * PARKING_COLS, 800, 100, null, null, 1, 0.3);
        parkings.add(p1);
        parkings.add(p2);
        drawParkingLayout();  // Appel directement dans start() pour dessiner tout en un

        generateCars();

        Scene scene = new Scene(root);
        scene.widthProperty().addListener((observable, oldWidth, newWidth) -> resizeCanvas());
        scene.heightProperty().addListener((observable, oldHeight, newHeight) -> resizeCanvas());

        primaryStage.setTitle("Simulation de Parking");
        primaryStage.setScene(scene);
        primaryStage.show();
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

        // Ajouter l'action au clic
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
    private LineChart<String, Number> createLineChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Temps (en secondes)");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Taux d'occupation (%)");

        LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setTitle("Évolution des taux d'occupation");

        // Initialiser les séries pour P1 et P2
        seriesP1 = new XYChart.Series<>();
        seriesP1.setName("Parking P1");

        seriesP2 = new XYChart.Series<>();
        seriesP2.setName("Parking P2");

        // Ajouter les séries au graphique
        lineChart.getData().addAll(seriesP1, seriesP2);

        return lineChart;
    }

    public static void updateLineChart(Parking parking) {
        double tauxOccupation = parking.getNbrPlacesOccupees() / (double) parking.getNbrPlaces() * 100;
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000); // Temps en secondes

        if (parking.getNom().equals("P1")) {
            seriesP1.getData().add(new XYChart.Data<>(timestamp, tauxOccupation));
        } else if (parking.getNom().equals("P2")) {
            seriesP2.getData().add(new XYChart.Data<>(timestamp, tauxOccupation));
        }
    }



    private synchronized void drawParkingLayout() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double widthFactor = canvas.getWidth() / (double) WIDTH;
        double heightFactor = canvas.getHeight() / (double) HEIGHT;

        gc.setFill(Color.DARKGRAY);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        drawRoads(gc, widthFactor, heightFactor);

        // Dessiner directement les places de parking sans appeler une méthode externe
        gc.setFill(Color.LIGHTGRAY);


        // Calcul de la largeur et de la hauteur des parkings avec mise à l'échelle
        int parkingWidth = (int) ((PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN)) * widthFactor);
        int parkingHeight = (int) ((PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) * heightFactor);

        // Calcul de la position du parking de droite en fonction de la largeur du canevas
        // Calcul correct de la position de départ du parking de droite
        int rightParkingStartX = (int) (WIDTH - PARKING_START_X - (PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN)));


// Création des parkings et des places de stationnement
        for (int p = 0; p < 2; p++) {
            int startX = (p == 0) ? PARKING_START_X : rightParkingStartX;
            int startY = PARKING_START_Y;

            for (int row = 0; row < PARKING_ROWS; row++) {
                for (int col = 0; col < PARKING_COLS; col++) {
                    double x = startX + col * (SLOT_WIDTH + SLOT_MARGIN);
                    double y = startY + row * (SLOT_HEIGHT + SLOT_MARGIN);

                    gc.setFill(Color.LIGHTGRAY);
                    gc.fillRect(x * widthFactor, y * heightFactor, SLOT_WIDTH * widthFactor, SLOT_HEIGHT * heightFactor);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRect(x * widthFactor, y * heightFactor, SLOT_WIDTH * widthFactor, SLOT_HEIGHT * heightFactor);

                    String parkingName = (p == 0) ? "P1" : "P2";
                    Slot slot = new Slot(slotIndex++, x, y, parkingName);
                    slots.add(slot);
                }
            }
        }
    }


    private void drawRoads(GraphicsContext gc, double widthFactor, double heightFactor) {
        gc.setFill(Color.BLACK);

        // Route centrale verticale
        gc.fillRect((WIDTH / 2.0 - ROAD_WIDTH / 2.0) * widthFactor, 0, ROAD_WIDTH * widthFactor, canvas.getHeight());

        // Calcul des positions des routes horizontales
        int p1Y = (int) ((PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2) * heightFactor);
        int p2Y = (int) ((PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2) * heightFactor);

        // Route horizontale pour P1 (à gauche)
        gc.fillRect((WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 80) * widthFactor, p1Y - 10,
                100 * widthFactor, ROAD_WIDTH * heightFactor);

        // Route horizontale pour P2 (à droite)
        gc.fillRect((WIDTH / 2.0 + ROAD_WIDTH / 2.0 - 20) * widthFactor, p2Y - 10,
                100 * widthFactor, ROAD_WIDTH * heightFactor);

        // Bordures jaunes
        gc.setStroke(Color.YELLOW);
        gc.setLineWidth(6 * Math.min(widthFactor, heightFactor));

        // Bordure pour P1
        gc.strokeLine((WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 80) * widthFactor,
                p1Y - 10,
                (WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 80) * widthFactor,
                (p1Y - 10) + ROAD_WIDTH * heightFactor);

        // Bordure pour P2
        gc.strokeLine((WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 80) * widthFactor,
                p2Y - 10,
                (WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 80) * widthFactor,
                (p2Y - 10) + ROAD_WIDTH * heightFactor);

        // Marquages blancs sur la route centrale
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(4 * Math.min(widthFactor, heightFactor));

        for (int y = 0; y < canvas.getHeight(); y += 40) {
            gc.strokeLine((WIDTH / 2.0 - ROAD_WIDTH / 4.0) * widthFactor, y,
                    (WIDTH / 2.0 - ROAD_WIDTH / 4.0) * widthFactor, y + 20);
            gc.strokeLine((WIDTH / 2.0 + ROAD_WIDTH / 4.0) * widthFactor, y,
                    (WIDTH / 2.0 + ROAD_WIDTH / 4.0) * widthFactor, y + 20);
        }
    }


    private void generateCars() {
        List<Vehicule> vehicules = loadVehicules(); // Charger les véhicules depuis le fichier

        new Thread(() -> {
            for (Vehicule vehicule : vehicules) {
                try {
                    double startX = WIDTH / 2.0 - ROAD_WIDTH / 2.0;
                    double startY = HEIGHT - 50;

                    Car car = new Car(startX, startY, vehicule.getRegistration(), "voiture", vehicule.isAbonne(), vehicule.getPrixPropose());
                    cars.add(car);

                    javafx.application.Platform.runLater(() -> root.getChildren().add(car.getImageView()));

                    // Animation initiale vers le centre de la route
                    car.driveTo(startX, HEIGHT / 2.0);
                    Thread.sleep(3000); // Temps pour atteindre le centre

                    Parking assignedParking = NegociationManager.trouverParking(vehicule, parkings);
                    if (assignedParking != null) {
                        LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se dirige vers le parking " + assignedParking.getNom());

                        double[][] path;
                        boolean turnLeft = assignedParking.getNom().equals("P1"); // Tourne à gauche pour P1

                        if (turnLeft) {
                            path = new double[][]{
                                    {WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50, HEIGHT / 2.0}, // Vers l'entrée du parking P1
                                    {assignedParking.getX() + SLOT_WIDTH * 2, HEIGHT / 2.0}, // Vers l'allée du parking P1
                                    {getNextAvailableSlot(assignedParking).getX(), getNextAvailableSlot(assignedParking).getY()} // Vers la place assignée
                            };
                        } else {
                            path = new double[][]{
                                    {WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 50, HEIGHT / 2.0}, // Vers l'entrée du parking P2
                                    {assignedParking.getX() - SLOT_WIDTH * 2, HEIGHT / 2.0}, // Vers l'allée du parking P2
                                    {getNextAvailableSlot(assignedParking).getX(), getNextAvailableSlot(assignedParking).getY()} // Vers la place assignée
                            };
                        }

                        car.driveThroughPath(path, turnLeft); // Déplacement avec rotation selon la direction

                        Slot slot = getNextAvailableSlot(assignedParking);
                        if (slot != null) {
                            slot.setOccupied(true); // Marquer la place comme occupée
                            assignedParking.stationner(vehicule); // Stationner le véhicule
                        } else {
                            LOGGER.warning("❌ Aucun slot disponible pour " + vehicule.getRegistration() + ". Il quitte.");
                            car.driveTo(WIDTH / 2.0 - ROAD_WIDTH / 2.0, -100); // Quitter par le haut
                        }
                    } else {
                        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne trouve pas de place ou négociation échouée.");
                        car.driveTo(WIDTH / 2.0 - ROAD_WIDTH / 2.0, -100); // Quitter par le haut
                    }

                    Thread.sleep(2000); // Délai avant l'apparition du prochain véhicule

                } catch (InterruptedException e) {
                    LOGGER.warning("Erreur lors de l'entrée des véhicules : " + e.getMessage());
                }
            }
        }).start();
    }


    private Slot getNextAvailableSlot(Parking parking) {
        for (Slot slot : slots) {
            if (!slot.isOccupied() && slot.getParkingName().equals(parking.getNom())) {
                return slot; // Retourne le premier slot libre dans le parking assigné
            }
        }
        return null; // Aucun slot disponible dans ce parking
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

}
