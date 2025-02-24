package sa4.gestion_parkings;

import java.util.Random;
import java.util.logging.Logger;

public class Vehicule extends Thread {
    private static final Logger LOGGER = Logger.getLogger(Vehicule.class.getName());

    private final String registration;
    private final boolean isAbonne;
    private final double prixPropose;
    private Parking parking; // Changer de final à non-final pour pouvoir modifier la valeur
    private int place;

    public Vehicule(String registration, boolean isAbonne, double prixPropose, Parking parking) {
        this.registration = registration;
        this.isAbonne = isAbonne;
        this.prixPropose = prixPropose;
        this.parking = parking;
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

    public int getPlace() {
        return place;
    }

    public void setPlace(int place) {
        this.place = place;
    }

    public Parking getAssignedParking() {
        return parking; // Retourner le parking assigné
    }

    public void setAssignedParking(Parking parking) {
        this.parking = parking; // Modifier le parking assigné
    }

    @Override
    public void run() {
        try {
            parking.stationner(this);

            Random random = new Random();
            Thread.sleep(random.nextInt(2000) + 10000);

            parking.sortir(this);
        } catch (Exception e) {
            LOGGER.warning("Erreur lors du stationnement du véhicule " + registration + " : " + e.getMessage());
        }
    }

    public double augmenterPrixPropose() {
        return this.prixPropose * 1.05;
    }
}

