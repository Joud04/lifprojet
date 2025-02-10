package sa4.gestion_parkings;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.logging.Logger;

public class NegociationManager {
    private static final Logger LOGGER = Logger.getLogger(NegociationManager.class.getName());

    public static boolean negocier(Vehicule vehicule, Parking p1, Parking p2) {
        double prixP1 = 10.0;
        double prixP2 = 7.0;

        LocalTime heureActuelle = LocalTime.now();
        DayOfWeek jourActuel = LocalDate.now().getDayOfWeek();

        // Ajustements des prix pour le week-end et la nuit
        if (jourActuel == DayOfWeek.SATURDAY || jourActuel == DayOfWeek.SUNDAY) {
            prixP1 += 5;
            prixP2 += 5;
        }
        if (heureActuelle.isAfter(LocalTime.of(20, 0)) || heureActuelle.isBefore(LocalTime.of(5, 0))) {
            prixP1 += 2;
            prixP2 += 2;
        }

        // Réduction pour les abonnés
        if (vehicule.isAbonne()) {
            prixP1 *= 0.6;
            prixP2 *= 0.6;
        }

        // Vérification de la disponibilité des places et du prix
        if (p1 != null && p1.isPlaceDisponible() && vehicule.getPrixPropose() >= prixP1) {
            LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking P1 (prix proposé : " + vehicule.getPrixPropose() + "€).");
            p1.stationner(vehicule);
            return true;
        }
        else if (p2 != null) { // Vérifier que p2 n'est pas null avant d'y accéder
            if (p2.isPlaceDisponible() && vehicule.getPrixPropose() >= prixP2) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking P2 (prix proposé : " + vehicule.getPrixPropose() + "€).");
                p2.stationner(vehicule);
                return true;
            }
        } else {
            LOGGER.severe("❌ ERREUR : Le parking P2 est null ! Vérifiez son initialisation.");
        }

        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne peut pas se garer, prix proposé trop bas ou pas de place disponible.");
        return false;
    }
}
