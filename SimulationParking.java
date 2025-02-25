package sa4.gestion_parkings;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class SimulationParking extends Application {
    private static final Logger LOGGER = Logger.getLogger(SimulationParking.class.getName());

    private static final int WIDTH = 1200;
    private static final int HEIGHT = 800;
    private static final int PARKING_ROWS = 12;
    private static final int PARKING_COLS = 12;
    private static final int SLOT_WIDTH = 35;
    private static final int SLOT_HEIGHT = 55;
    private static final int SLOT_MARGIN = 5;
    private static final int ROAD_WIDTH = 100;
    private static final int PARKING_START_X = 1;
    private static final int PARKING_START_Y = 1;
    private static final int DELAY_BETWEEN_CARS = 2000; // 2 secondes
    private static final String VEHICULES_FILE = "src/main/resources/data/vehicules.txt";

    private Pane root;
    private Canvas canvas;
    private List<Car> cars;
    private List<Parking> parkings;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        root = new Pane();
        canvas = new Canvas(WIDTH, HEIGHT);
        root.getChildren().add(canvas);
        cars = new ArrayList<>();
        parkings = new ArrayList<>();
        // Initialiser les parkings
        Parking p1 = new Parking("P1", PARKING_ROWS * PARKING_COLS, 100, 100, null, null, 1);
        Parking p2 = new Parking("P2", PARKING_ROWS * PARKING_COLS, 800, 100, null, null, 1);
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
            // Définir la position de départ pour chaque parking (gauche ou droite)
            int startX = (p == 0) ? PARKING_START_X : rightParkingStartX;
            int startY = (int) (PARKING_START_Y * heightFactor);

            // Dessiner les places de parking
            for (int row = 0; row < PARKING_ROWS; row++) {
                for (int col = 0; col < PARKING_COLS; col++) {
                    // Calculer la position de chaque place de parking avec mise à l'échelle
                    double x = startX + col * (SLOT_WIDTH + SLOT_MARGIN);//modifier positionnemnt vers la gauche
                    double y = startY +20 + row * (SLOT_HEIGHT + SLOT_MARGIN);//modifier positionnement de haut si on veut le rendre en haut ou bas avec le +20

                    // Dessiner la place de parking
                    gc.fillRect(x * widthFactor, y * heightFactor, SLOT_WIDTH * widthFactor, SLOT_HEIGHT * heightFactor);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRect(x * widthFactor, y * heightFactor, SLOT_WIDTH * widthFactor, SLOT_HEIGHT * heightFactor);
                }
            }
        }

    }


    private void drawRoads(GraphicsContext gc, double widthFactor, double heightFactor) {
        gc.setFill(Color.BLACK);
        gc.fillRect((WIDTH / 2.0 - ROAD_WIDTH / 2.0) * widthFactor, 0, ROAD_WIDTH * widthFactor, canvas.getHeight());

        // Dessiner les routes horizontales
        int parkingWidth = PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN);
        int p1Y = (int) ((PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2) * heightFactor);
        int p2Y = (int) ((PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2) * heightFactor);

        // Route horizontale pour P1 (à gauche)
        gc.fillRect((WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50) * widthFactor, p1Y - 20, 60 * widthFactor, ROAD_WIDTH * heightFactor);
        // Route horizontale pour P2 (à droite)
        gc.fillRect((WIDTH / 2.0 + ROAD_WIDTH / 2.0 - 23) * widthFactor, p2Y - 20, 60 * widthFactor, ROAD_WIDTH * heightFactor);

        // Bordures et marquages des routes
        gc.setStroke(Color.YELLOW);
        gc.setLineWidth(6 * Math.min(widthFactor, heightFactor));

        // Bordures
        gc.strokeLine((WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50) * widthFactor, p1Y - 20,
                (WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50) * widthFactor, (p1Y - 20) + ROAD_WIDTH * heightFactor);

        gc.strokeLine((WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 37) * widthFactor, p2Y - 20,
                (WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 37) * widthFactor, (p2Y - 20) + ROAD_WIDTH * heightFactor);

        gc.setStroke(Color.WHITE);
        gc.setLineWidth(4 * Math.min(widthFactor, heightFactor));
        for (int y = 0; y < canvas.getHeight(); y += 40) {
            gc.strokeLine((WIDTH / 2.0 - ROAD_WIDTH / 4.0) * widthFactor, y, (WIDTH / 2.0 - ROAD_WIDTH / 4.0) * widthFactor, y + 20);
            gc.strokeLine((WIDTH / 2.0 + ROAD_WIDTH / 4.0) * widthFactor, y, (WIDTH / 2.0 + ROAD_WIDTH / 4.0) * widthFactor, y + 20);
        }
    }


    private void generateCars() {
        List<Vehicule> vehicules = loadVehicules(); // Charger les véhicules depuis le fichier
        Random rand = new Random();

        new Thread(() -> { // Thread séparé pour gérer l'entrée des voitures
            for (Vehicule vehicule : vehicules) {
                try {
                    // Position initiale au point rouge (bas de la route centrale)
                    double startX = WIDTH / 2.0 - 15; // Centrer sur la route
                    double startY = HEIGHT - 50;     // Bas de la fenêtre

                    // Créer une voiture avec les informations du véhicule
                    Car car = new Car(startX, startY, vehicule.getRegistration(), "voiture", vehicule.isAbonne(), vehicule.getPrixPropose());
                    cars.add(car);

                    javafx.application.Platform.runLater(() -> root.getChildren().add(car.getImageView()));

                    // Animation : suivre la flèche verte (monter verticalement)
                    car.driveTo(startX, HEIGHT / 2.0);

                    // Temps pour atteindre le centre de la route
                    Thread.sleep(3000);

                    // Négocier une place via NegociationManager
                    Parking assignedParking = NegociationManager.trouverParking(vehicule, parkings);
                    if (assignedParking != null) {
                        LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se dirige vers le parking " + assignedParking.getNom());

                        // Déterminer si le parking est P1 ou P2 pour suivre la bonne flèche
                        if (assignedParking.getNom().equals("P1")) {
                            car.driveTo(WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50, HEIGHT / 2.0); // Suivre la flèche bleue
                            Thread.sleep(2000); // Attendre avant d'aller à la place
                            car.driveTo(assignedParking.getX(), assignedParking.getY());   // Aller à la place dans P1
                        } else if (assignedParking.getNom().equals("P2")) {
                            car.driveTo(WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 50, HEIGHT / 2.0); // Suivre la flèche orange
                            Thread.sleep(2000); // Attendre avant d'aller à la place
                            car.driveTo(assignedParking.getX(), assignedParking.getY());   // Aller à la place dans P2
                        }

                        // Stationner après avoir atteint le parking
                        assignedParking.stationner(vehicule);
                    } else {
                        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne trouve pas de place et quitte.");

                        // Animation : suivre la flèche violette pour quitter par le haut
                        car.driveTo(WIDTH / 2.0 - 15, 0); // Quitter par le haut
                    }

                    Thread.sleep(2000); // Délai avant l'apparition du prochain véhicule
                } catch (InterruptedException e) {
                    LOGGER.warning("Erreur lors de l'entrée des véhicules : " + e.getMessage());
                }
            }
        }).start();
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
            if (NegociationManager.negocier(vehicule, parking, null)) {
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
