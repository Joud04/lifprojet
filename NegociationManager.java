package sa4.gestion_parkings;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.logging.Logger;
import java.util.List;

public class NegociationManager {
    private static final Logger LOGGER = Logger.getLogger(NegociationManager.class.getName());

    public static boolean negocier(Vehicule vehicule, Parking p1, Parking p2) {
        double prixInitialP1 = 10.0;
        double prixInitialP2 = 7.0;

        LocalTime heureActuelle = LocalTime.now();
        DayOfWeek jourActuel = LocalDate.now().getDayOfWeek();

        // Ajustements des prix pour le week-end et la nuit
        if (jourActuel == DayOfWeek.SATURDAY || jourActuel == DayOfWeek.SUNDAY) {
            prixInitialP1 += 5;
            prixInitialP2 += 5;
        }
        if (heureActuelle.isAfter(LocalTime.of(20, 0)) || heureActuelle.isBefore(LocalTime.of(5, 0))) {
            prixInitialP1 += 2;
            prixInitialP2 += 2;
        }

        // Réduction pour les abonnés
        if (vehicule.isAbonne()) {
            prixInitialP1 *= 0.6;
            prixInitialP2 *= 0.6;
        }

        // Négociation pour P1
        double prixFinalP1 = negocierPrix(vehicule, p1, prixInitialP1);

        // Si la négociation avec P1 échoue, essayer avec P2
        if (prixFinalP1 == -1 && p2 != null) {
            double prixFinalP2 = negocierPrix(vehicule, p2, prixInitialP2);
            if (prixFinalP2 != -1) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p2.getNom() + " au prix de " + prixFinalP2 + "€.");
                p2.stationner(vehicule);
                return true;
            }
        } else if (prixFinalP1 != -1) {
            LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p1.getNom() + " au prix de " + prixFinalP1 + "€.");
            p1.stationner(vehicule);
            return true;
        }

        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne peut pas se garer.");
        return false;
    }

    private static double negocierPrix(Vehicule vehicule, Parking parking, double prixInitial) {
        double prixPropose = vehicule.getPrixPropose();
        double prixParking = prixInitial;
        int tours = 0;
        final int MAX_TOURS = 3;

        while (tours < MAX_TOURS) {
            LOGGER.info("Tour " + (tours + 1) + " - " + parking.getNom() + " propose : " + prixParking + "€, " +
                    vehicule.getRegistration() + " propose : " + prixPropose + "€");

            if (prixPropose >= prixParking) {
                return prixParking;
            }

            prixParking = parking.reduirePrix(prixParking);
            prixPropose = vehicule.augmenterPrixPropose();
            tours++;
        }

        return -1; // Échec de la négociation
    }
    public static Parking trouverParking(Vehicule vehicule, List<Parking> parkings) {
        LOGGER.info("Recherche d'un parking pour le véhicule " + vehicule.getRegistration());

        for (Parking parking : parkings) {
            LOGGER.info("Vérification du parking " + parking.getNom());
            if (parking.isPlaceDisponible()) {
                LOGGER.info("Parking trouvé : " + parking.getNom());
                return parking; // Retourne le premier parking avec une place libre
            }
        }

        LOGGER.warning("Aucun parking disponible trouvé pour le véhicule " + vehicule.getRegistration());
        return null; // Aucun parking disponible
    }


}
