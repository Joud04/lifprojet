package sa4.gestion_parkings;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.io.IOException; // Import de IOException
import java.util.ArrayList;
import java.util.List;

public class ParkingSystemUI {
    private Pane root;
    private List<Vehicule> vehicules = new ArrayList<>();
    private final double parking1X = 300;
    private final double parking1Y = 200;
    private final double parking2X = 600;
    private final double parking2Y = 200;

    public ParkingSystemUI() {
        root = new Pane();
        initialiserUI();
    }

    public Pane getRoot() {
        return root;
    }

    private void initialiserUI() {
        // Ajouter les parkings
        Rectangle parking1 = new Rectangle(parking1X, parking1Y, 200, 250);
        parking1.setFill(Color.LIGHTGRAY);
        parking1.setStroke(Color.BLACK);
        root.getChildren().add(parking1);

        Rectangle parking2 = new Rectangle(parking2X, parking2Y, 150, 200);
        parking2.setFill(Color.LIGHTGRAY);
        parking2.setStroke(Color.BLACK);
        root.getChildren().add(parking2);

        // Ajouter des véhicules
        initialiserVehicules();
        for (Vehicule v : vehicules) {
            root.getChildren().add(v.getRepresentation());
        }

        // Simuler les négociations et déplacements
        vehicules.forEach(this::negocierEtDeplacer);
    }

    private void initialiserVehicules() {
        try {
            // Charger les véhicules depuis le fichier
            vehicules = VehiculeLoader.chargerVehicules();
        } catch (IOException e) {
            System.err.println("Erreur lors du chargement des véhicules depuis le fichier : " + e.getMessage());
        }
    }

    private void negocierEtDeplacer(Vehicule vehicule) {
        new Thread(() -> {
            double vitesse = 2;

            // Déplacement vers le premier parking
            vehicule.deplacerVers(parking1X + 50, parking1Y + 75, vitesse);
            attendre(2000);

            // Négociation avec le parking 1
            if (negocierAvecParking(vehicule, 8.0)) {
                System.out.println(vehicule.getRegistration() + " accepté par Parking 1");
                return;
            }

            // Déplacement vers le deuxième parking
            vehicule.deplacerVers(parking2X + 50, parking2Y + 75, vitesse);
            attendre(2000);

            // Négociation avec le parking 2
            if (negocierAvecParking(vehicule, 7.0)) {
                System.out.println(vehicule.getRegistration() + " accepté par Parking 2");
                return;
            }

            // Si aucun parking n'accepte, le véhicule sort
            vehicule.deplacerVers(800, 600, vitesse);
            System.out.println(vehicule.getRegistration() + " a quitté la carte");
        }).start();
    }

    private boolean negocierAvecParking(Vehicule vehicule, double prixMax) {
        return vehicule.getPrixPropose() <= prixMax;
    }

    private void attendre(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
