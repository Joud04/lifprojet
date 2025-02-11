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

        drawParkingLayout();
        generateCars();

        Scene scene = new Scene(root, WIDTH, HEIGHT);
        primaryStage.setTitle("Simulation de Parking");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void drawParkingLayout() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.DARKGRAY);
        gc.fillRect(0, 0, WIDTH, HEIGHT);

        drawRoads(gc);  // Garde la route verticale, mais on supprime la route horizontale
        drawParkingSlots(gc);
    }
    private void drawRoads(GraphicsContext gc) {
        gc.setFill(Color.BLACK);
        gc.fillRect(WIDTH / 2.0 - ROAD_WIDTH / 2.0, 0, ROAD_WIDTH, HEIGHT); // Route verticale

        // Dessiner les routes horizontales pour relier la route verticale aux parkings
        int parkingWidth = PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN);
        int p1Y = PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2;  // Y de P1
        int p2Y = PARKING_START_Y + 20 + (PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN)) / 2;  // Y de P2

        // Route horizontale pour P1 (à gauche)
        gc.fillRect(WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50, p1Y - 20, 60, ROAD_WIDTH); // Relier la route à P1
        // Route horizontale pour P2 (à droite)
        gc.fillRect(WIDTH / 2.0 + ROAD_WIDTH / 2.0 - 23, p2Y - 20, 60, ROAD_WIDTH); // Relier la route à P2

        // Ajout des lignes de bordure colorées sur les routes horizontales
        gc.setStroke(Color.YELLOW); // Couleur choisie pour les bordures
        gc.setLineWidth(6);

        // Bordure gauche de la route horizontale pour P1
        gc.strokeLine(WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50, p1Y - 20, WIDTH / 2.0 - ROAD_WIDTH / 2.0 - 50, p1Y - 20 + ROAD_WIDTH);



        // Bordure droite de la route horizontale pour P2
        gc.strokeLine(WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 37, p2Y - 20, WIDTH / 2.0 + ROAD_WIDTH / 2.0 + 37, p2Y - 20 + ROAD_WIDTH);

        // Ajout des lignes de marquage de route
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(4);
        for (int y = 0; y < HEIGHT; y += 40) {
            gc.strokeLine(WIDTH / 2.0 - ROAD_WIDTH / 4.0, y, WIDTH / 2.0 - ROAD_WIDTH / 4.0, y + 20);
            gc.strokeLine(WIDTH / 2.0 + ROAD_WIDTH / 4.0, y, WIDTH / 2.0 + ROAD_WIDTH / 4.0, y + 20);
        }
    }
    private void drawParkingSlots(GraphicsContext gc) {
        gc.setFill(Color.LIGHTGRAY);

        // Calculer la largeur et la hauteur du parking
        int parkingWidth = PARKING_COLS * (SLOT_WIDTH + SLOT_MARGIN);
        int parkingHeight = PARKING_ROWS * (SLOT_HEIGHT + SLOT_MARGIN);

        // Position des 2 parkings côte à côte
        int[][] parkingPositions = {
                {PARKING_START_X, PARKING_START_Y},  // p1 (à gauche)
                {PARKING_START_X + parkingWidth + 190, PARKING_START_Y}  // p2 (à droite, après p1 avec un espacement de 50)
        };

        // Création des parkings
        for (int p = 0; p < 2; p++) {
            int startX = parkingPositions[p][0];
            int startY = parkingPositions[p][1];

            // Création du parking et ajout à la liste
            Parking parking = new Parking(p + 1, startX, startY, new StrategiePremierLibre(), new Main(), 1);
            parkings.add(parking);

            // Décalage des emplacements des places de parking pour mieux les contenir dans le cadre
            int offsetX = startX + 20;  // Décalage horizontal
            int offsetY = startY + 20;  // Décalage vertical

            // Dessiner les places de parking
            for (int row = 0; row < PARKING_ROWS; row++) {
                for (int col = 0; col < PARKING_COLS; col++) {
                    // Nouvelle position pour chaque place
                    double x = offsetX + col * (SLOT_WIDTH + SLOT_MARGIN);
                    double y = offsetY + row * (SLOT_HEIGHT + SLOT_MARGIN);

                    // Dessiner la place de parking
                    gc.fillRect(x, y, SLOT_WIDTH, SLOT_HEIGHT);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRect(x, y, SLOT_WIDTH, SLOT_HEIGHT);
                }
            }
        }
    }




    private void generateCars() {
        List<Vehicule> vehicules = loadVehicules();
        Random rand = new Random();

        for (Vehicule vehicule : vehicules) {
            int startX = (int) (rand.nextDouble() * (WIDTH - SLOT_WIDTH));
            int startY = (int) (rand.nextDouble() * (HEIGHT - SLOT_HEIGHT));


            // Créer la voiture avec les informations du véhicule
            Car car = new Car(startX, startY, vehicule.getRegistration(), "voiture", vehicule.isAbonne(), vehicule.getPrixPropose());
            cars.add(car);
            root.getChildren().add(car.getImageView());

            Parking parking = assignParking(vehicule);
            if (parking != null) {
                car.driveTo(parking.getX(), parking.getY());
            }
        }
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
}
