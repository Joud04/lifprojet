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
            LOGGER.info("🚗 Le véhicule " + registration + " démarre depuis le point d'entrée.");
            Thread.sleep(2000); // Temps avant que le véhicule entre dans la simulation

            NegociationManager negociationManager = new NegociationManager();
            this.parking = negociationManager.trouverParking(this, parkings);

            if (this.parking != null) {
                LOGGER.info("🚗 Le véhicule " + registration + " se dirige vers le parking " + parking.getNom());
                Thread.sleep(3000); // Simule le trajet vers le parking

                parking.stationner(this); // Stationner dans le parking
                LOGGER.info("🚗 Le véhicule " + registration + " est garé.");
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
