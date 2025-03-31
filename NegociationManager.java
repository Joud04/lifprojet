package sa4.gestion_parkings;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class NegociationManager {

    private static final Logger LOGGER = Logger.getLogger(NegociationManager.class.getName());
    private static int parkingCounter = 0;

    /**
     * Gère la négociation entre un véhicule et les parkings.
     */
    public static boolean negocier(Vehicule vehicule, Parking p1, Parking p2, double speedMultiplier) {
        double prixInitialP1 = 10.0; // Tarif initial pour P1
        double prixInitialP2 = 7.0;  // Tarif initial pour P2

        // Ajustements des prix pour le week-end et la nuit
        LocalTime heureActuelle = LocalTime.now();
        DayOfWeek jourActuel = LocalDate.now().getDayOfWeek();

        if (jourActuel == DayOfWeek.SATURDAY || jourActuel == DayOfWeek.SUNDAY) {
            prixInitialP1 += 5; // Augmentation pour le week-end
            prixInitialP2 += 5;
        }

        if (heureActuelle.isAfter(LocalTime.of(20, 0)) || heureActuelle.isBefore(LocalTime.of(5, 0))) {
            prixInitialP1 += 2; // Augmentation pour la nuit
            prixInitialP2 += 2;
        }

        // Réduction pour les abonnés
        if (vehicule.isAbonne()) {
            prixInitialP1 *= 0.6; // Réduction de 40% pour P1
            prixInitialP2 *= 0.6; // Réduction de 40% pour P2
        }

        // Augmentation des prix si le parking est presque plein (+75%)
        if (p1 != null && p1.getNbrPlacesOccupees() >= p1.getNbrPlaces() * 0.75) {
            prixInitialP1 *= 1.25; // Augmentation de 25%
        }
        if (p2 != null && p2.getNbrPlacesOccupees() >= p2.getNbrPlaces() * 0.75) {
            prixInitialP2 *= 1.25; // Augmentation de 25%
        }

        // Négociation avec P1
        if (p1 != null && p1.isPlaceDisponible()) {
            double prixFinalP1 = negocierPrix(vehicule, p1, prixInitialP1, speedMultiplier);
            if (prixFinalP1 != -1) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p1.getNom() + " au prix de " + prixFinalP1 + "€.");
                return true;
            }
        }

        // Négociation avec P2
        if (p2 != null && p2.isPlaceDisponible()) {
            double prixFinalP2 = negocierPrix(vehicule, p2, prixInitialP2, speedMultiplier);
            if (prixFinalP2 != -1) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p2.getNom() + " au prix de " + prixFinalP2 + "€.");
                return true;
            }
        }

        LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() + " ne trouve pas de place ou prix convenable et quitte.");
        return false; // Échec de la négociation
    }

    // Ajuster la méthode negocierPrix pour inclure le multiplicateur de vitesse
    private static double negocierPrix(Vehicule vehicule, Parking parking, double prixInitial, double speedMultiplier) {
        double prixPropose = vehicule.getPrixPropose();
        double prixParking = prixInitial;
        int tours = 0;
        final int MAX_TOURS = 3; // Nombre maximum de tours de négociation

        while (tours < MAX_TOURS) {
            LOGGER.info("Tour " + (tours + 1) + " - " + parking.getNom() + " propose : " + prixParking + "€, "
                    + vehicule.getRegistration() + " propose : " + prixPropose + "€");

            if (prixPropose >= prixParking) {
                return prixParking; // Accord trouvé
            }

            // Ajustement des propositions
            prixParking = parking.reduirePrix(prixParking); // Réduction du parking (-5%)
            prixPropose = vehicule.augmenterPrixPropose(); // Augmentation du véhicule (+5%)
            tours++;

            // Ajouter un délai ajusté par le multiplicateur de vitesse
            try {
                Thread.sleep((long) (500 / speedMultiplier)); // Délai ajusté par le multiplicateur de vitesse
            } catch (InterruptedException e) {
                LOGGER.warning("Erreur de synchronisation pendant la négociation du véhicule.");
            }
        }

        return -1; // Échec de la négociation après MAX_TOURS
    }

    /**
     * Méthode pour trouver un parking en fonction des préférences et des disponibilités.
     */
    public static Parking trouverParking(Vehicule vehicule, List<Parking> parkings, double speedMultiplier) {
        Parking p1 = parkings.size() > 0 ? parkings.get(0) : null; // Premier parking (P1)
        Parking p2 = parkings.size() > 1 ? parkings.get(1) : null; // Deuxième parking (P2)

        LOGGER.info("🔍 Recherche d'un parking pour le véhicule " + vehicule.getRegistration());

        // Alterner entre P1 et P2 en utilisant le compteur
        if (p1 != null && p2 != null) {
            if (parkingCounter % 2 == 0) {
                if (p1.isPlaceDisponible()) {
                    parkingCounter++;
                    LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p1.getNom());
                    return p1;
                } else if (p2.isPlaceDisponible()) {
                    parkingCounter++;
                    LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p2.getNom());
                    return p2;
                }
            } else {
                if (p2.isPlaceDisponible()) {
                    parkingCounter++;
                    LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p2.getNom());
                    return p2;
                } else if (p1.isPlaceDisponible()) {
                    parkingCounter++;
                    LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p1.getNom());
                    return p1;
                }
            }
        } else if (p1 != null && p1.isPlaceDisponible()) {
            LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p1.getNom());
            return p1;
        } else if (p2 != null && p2.isPlaceDisponible()) {
            LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " choisit le parking " + p2.getNom());
            return p2;
        }

        LOGGER.warning("❌ Aucun parking disponible pour le véhicule " + vehicule.getRegistration());
        return null; // Aucun parking disponible
    }

}
