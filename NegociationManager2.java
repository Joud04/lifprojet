package sa4.gestion_parkings;

import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class NegociationManager2 {

    private static final Logger LOGGER = Logger.getLogger(NegociationManager2.class.getName());
    private static final Random random = new Random();

    /**
     * Gère la négociation dynamique entre un véhicule et plusieurs parkings.
     */
    public static Parking negocier(Vehicule vehicule, List<Parking> parkings) {
        double prixPropose = vehicule.getPrixPropose();
        Parking parkingChoisi = null;
        double meilleurPrix = Double.MAX_VALUE;

        LOGGER.info("\n----------------------------------------");
        LOGGER.info("🚗 Véhicule " + vehicule.getRegistration() + " | Abonné : " + (vehicule.isAbonne() ? "Oui" : "Non") + " | Prix proposé : " + prixPropose + "€");
        LOGGER.info("----------------------------------------");

        // Mélanger la liste des parkings pour éviter un ordre fixe (P1 puis P2)
        List<Parking> shuffledParkings = parkings.stream().sorted((p1, p2) -> random.nextInt(3) - 1).toList();

        for (Parking parking : shuffledParkings) {
            if (parking.isPlaceDisponible()) {
                LOGGER.info("🏷️ Parking " + parking.getNom() + " reçoit une proposition de prix de " + prixPropose + "€ du véhicule.");

                // Appliquer une réduction pour les abonnés avant les tours
                double prixInitial = 10.0; // Prix identique pour tous les parkings
                if (vehicule.isAbonne()) {
                    prixInitial *= 0.6; // Réduction de 40% pour les abonnés
                    LOGGER.info("🏷️ Parking " + parking.getNom() + " applique une réduction pour abonnés. Prix initial réduit à " + prixInitial + "€.");
                }

                // Ajuster le prix après avoir reçu la proposition du véhicule
                double prixFinal = ajusterPrixSelonProposition(prixInitial, parking, prixPropose);

                LOGGER.info("✅ Parking " + parking.getNom() + " propose un prix final ajusté de " + prixFinal + "€.");
                if (prixFinal != -1 && prixFinal < meilleurPrix) {
                    meilleurPrix = prixFinal;
                    parkingChoisi = parking;
                }
            } else {
                LOGGER.info("❌ Parking " + parking.getNom() + " est plein.");
            }
        }

        if (parkingChoisi != null) {
            LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() +
                    " se gare dans le parking " + parkingChoisi.getNom() +
                    " au prix de " + meilleurPrix + "€.");

            // Créer une copie locale de parkingChoisi pour éviter l'erreur
            Parking finalParkingChoisi = parkingChoisi;

            // Mettre à jour le graphique en temps réel
            javafx.application.Platform.runLater(() -> SimulationParking2.updateLineChart(finalParkingChoisi));
        } else {
            LOGGER.info("❌ Le véhicule " + vehicule.getRegistration() +
                    " ne trouve pas de place et quitte.");
        }

        return parkingChoisi;
    }


    private static double ajusterPrixSelonProposition(double prixInitial, Parking parking, double prixPropose) {
        double prixFinal = prixInitial;
        int tours = 0;
        final int MAX_TOURS = 2; // Deux tours d'ajustement

        LOGGER.info("\n🔄 Début des ajustements de prix pour le parking " + parking.getNom());
        while (tours < MAX_TOURS) {
            // Réduction aléatoire entre 0% et 10%
            double reduction = random.nextDouble() * 0.10;

            // Si le prix proposé est proche du prix initial, appliquer une réduction plus importante
            if (prixPropose >= prixFinal * 0.9) {
                reduction += 0.05; // Bonus de réduction supplémentaire
            }

            prixFinal *= (1 - reduction);

            LOGGER.info("🔧 Tour " + (tours + 1) + ": Prix ajusté à " + String.format("%.2f", prixFinal) + "€.");
            tours++;
        }
        return negocierPrix(prixFinal, parking, prixPropose);
    }

    private static double negocierPrix(double prixInitial, Parking parking, double prixPropose) {
        double prixParking = prixInitial;
        int tours = 0;
        final int MAX_TOURS = 3; // Nombre maximum de tours de négociation

        LOGGER.info("\n🤝 Début des négociations entre le véhicule et le parking " + parking.getNom());
        while (tours < MAX_TOURS) {
            LOGGER.info("🌀 Tour de négociation " + (tours + 1) +
                    ": Parking propose : " + String.format("%.2f", prixParking) +
                    ", Véhicule propose : " + String.format("%.2f", prixPropose));

            if (prixPropose >= prixParking) {
                LOGGER.info("✅ Accord trouvé à un tarif de : " + String.format("%.2f", prixParking) + "€.");
                return prixParking; // Accord trouvé
            }

            // Ajustement des propositions
            prixParking *= 0.95; // Réduction du parking (-5%)
            prixPropose *= 1.05; // Augmentation du véhicule (+5%)
            tours++;
        }

        LOGGER.info("❌ Échec des négociations après " + MAX_TOURS + " tours.");
        return -1; // Échec de la négociation après MAX_TOURS
    }

}
