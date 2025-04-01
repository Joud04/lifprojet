package sa4.gestion_parkings;

import java.util.List;
import java.util.logging.Logger;

public class Vehicule extends Thread {
    private static final Logger LOGGER = Logger.getLogger(Vehicule.class.getName());

    private final String registration;
    private final boolean isAbonne;
    private double prixPropose;
    private Parking parking;
    private final List<Parking> parkings; // Liste des parkings disponibles
    private double speedMultiplier; // Ajout du multiplicateur de vitesse

    public Vehicule(String registration, boolean isAbonne, double prixPropose, List<Parking> parkings) {
        this.registration = registration;
        this.isAbonne = isAbonne;
        this.prixPropose = prixPropose;
        this.parkings = parkings;
        this.speedMultiplier = speedMultiplier; // Initialisation
    }
    public void setSpeedMultiplier(double speedMultiplier) {
        this.speedMultiplier = speedMultiplier; // Permet de mettre à jour dynamiquement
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
            LOGGER.info("🚗 Le véhicule " + registration + " démarre depuis le point d'entrée.");
            Thread.sleep((long) (1000 / speedMultiplier)); // Ajuster le temps d'attente

            NegociationManager negociationManager = new NegociationManager();
            this.parking = negociationManager.trouverParking(this, parkings, speedMultiplier);

            if (this.parking != null) {
                LOGGER.info("🚗 Le véhicule " + registration + " se dirige vers le parking " + parking.getNom());
                Thread.sleep((long) (3000 / speedMultiplier)); // Ajuster le trajet vers le parking

                parking.stationner(this);
                Thread.sleep(Long.MAX_VALUE);  // Reste stationné indéfiniment (véhicule ne quitte jamais)

            } else {
                LOGGER.info("❌ Le véhicule " + registration + " ne trouve pas de place et quitte la simulation.");
            }
        } catch (Exception e) {
            LOGGER.warning("Erreur lors du stationnement du véhicule " + registration + " : " + e.getMessage());
        }
    }


    public double augmenterPrixPropose() {
        this.prixPropose *= 1.05; // Augmente le prix proposé de 5%
        return this.prixPropose;
    }


}
