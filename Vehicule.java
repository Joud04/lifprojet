package sa4.gestion_parkings;

import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class Vehicule extends Thread {
    private static final Logger LOGGER = Logger.getLogger(Vehicule.class.getName());

    private final String registration;
    private final boolean isAbonne;
    private double prixPropose;
    private Parking parking;
    private final List<Parking> parkings; // Liste des parkings disponibles

    public Vehicule(String registration, boolean isAbonne, double prixPropose, List<Parking> parkings) {
        this.registration = registration;
        this.isAbonne = isAbonne;
        this.prixPropose = prixPropose;
        this.parkings = parkings;
    }

    public String getRegistration() {
        return registration;
    }

    public boolean isAbonne() {
        return isAbonne;
    }

    public double getPrixPropose() {
        return prixPropose;
    }

    @Override
    public void run() {
        try {
            while (true) {
                double speedMultiplier = 1.0; // Vous pouvez ajuster cette valeur selon vos besoins
                this.parking = NegociationManager.trouverParking(this, parkings, speedMultiplier); // Passer le multiplicateur de vitesse
                if (this.parking != null) {
                    LOGGER.info(this.registration + " est arrivé à " + this.parking.getNom());
                    break;
                }
                Thread.sleep(1000); // Attendre avant de réessayer
            }
        } catch (InterruptedException e) {
            LOGGER.warning("Erreur pendant la recherche de parking pour le véhicule : " + this.registration);
        }
    }

    public double augmenterPrixPropose() {
        this.prixPropose *= 1.05; // Augmente le prix proposé de 5%
        return this.prixPropose;
    }


}
