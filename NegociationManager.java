package sa4.gestion_parkings;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.logging.Logger;
import java.util.List;
import java.util.Random;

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

        // Négociation avec P1
        if (p1 != null && p1.isPlaceDisponible()) {
            double prixFinalP1 = negocierPrix(vehicule, p1, prixInitialP1);
            if (prixFinalP1 != -1) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p1.getNom() + " au prix de " + prixFinalP1 + "€.");
                return true;
            }
        }

        // Négociation avec P2
        if (p2 != null && p2.isPlaceDisponible()) {
            double prixFinalP2 = negocierPrix(vehicule, p2, prixInitialP2);
            if (prixFinalP2 != -1) {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare dans le parking " + p2.getNom() + " au prix de " + prixFinalP2 + "€.");
                return true;
            }
        }

        return false; // Échec de la négociation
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
    // Méthode pour trouver un parking en fonction du nombre de places occupées
    public static Parking trouverParking(Vehicule vehicule, List<Parking> parkings) {
        Random rand = new Random();
        double negociationSuccessRate = 0.7; // 70% de chance de réussir la négociation

        // Vérifier si la négociation réussit
        if (rand.nextDouble() < negociationSuccessRate) {
            // Logique actuelle pour trouver un parking disponible
            Parking p1 = parkings.get(0);
            Parking p2 = parkings.size() > 1 ? parkings.get(1) : null;

            // Utiliser un générateur aléatoire pour simuler une décision basée sur le facteur de préférence
            double randomValue = rand.nextDouble();

            // Par exemple, si le facteur de préférence de p1 est 0.7, il a 70% de chance d'être choisi
            if (randomValue < p1.getPreferenceFactor()) {
                boolean resultP1 = negocier(vehicule, p1, null);
                if (resultP1) {
                    return p1;
                }
            } else {
                boolean resultP2 = negocier(vehicule, null, p2);
                if (resultP2) {
                    return p2;
                }
            }

            // Si aucune négociation n'est réussie, essayer l'autre parking
            if (randomValue < p1.getPreferenceFactor()) {
                boolean resultP2 = negocier(vehicule, null, p2);
                if (resultP2) {
                    return p2;
                }
            } else {
                boolean resultP1 = negocier(vehicule, p1, null);
                if (resultP1) {
                    return p1;
                }
            }
        }

        // Négociation échouée, même si des places sont disponibles
        LOGGER.warning("❌ Négociation échouée pour le véhicule " + vehicule.getRegistration());
        return null; // Aucun parking trouvé
    }
}
