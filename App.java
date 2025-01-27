package sa4.gestion_parkings;

import javafx.application.Application;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class App extends Application {

    private Parking parking;

    @Override
    public void start(Stage primaryStage) {
        // Initialisation du parking avec 10 places, stratégie et choix de synchronisation
        int nbrPlaces = 10;
        IStrategy strategy;  // Assurez-vous d'implémenter IStrategy, exemple avec une stratégie simple
        strategy = new StrategiePremierLibre();
        int syncStrategy = 1; // 1 pour Semaphore, 2 pour Mutex

        // Initialisation de l'interface graphique (si nécessaire)
        this.parking = new Parking(nbrPlaces, strategy, this, syncStrategy);

        // Créer quelques véhicules pour tester
        Vehicule vehicule1 = new Vehicule("ABC123");
        Vehicule vehicule2 = new Vehicule("XYZ456");

        // Test de stationnement
        try {
            parking.stationner(vehicule1);  // La voiture 1 tente de se garer
            parking.stationner(vehicule2);  // La voiture 2 tente de se garer
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Test de sortie des véhicules
        parking.sortir(vehicule1);  // La voiture 1 tente de sortir
        parking.sortir(vehicule2);  // La voiture 2 tente de sortir
    }

    public void setRectangleColor(int col, int row, Color color) {
        // Cette méthode est utilisée pour changer la couleur dans l'interface graphique
        System.out.println("Changement de couleur à la position (" + col + ", " + row + ") en couleur " + color);
    }

    public void setRectangleText(int col, int row, String text) {
        // Cette méthode est utilisée pour changer le texte dans l'interface graphique
        System.out.println("Changement de texte à la position (" + col + ", " + row + ") en texte: " + text);
    }

    public static void main(String[] args) {
        launch(args);  // Lancer l'application JavaFX
    }
}
