package sa4.gestion_parkings.core;

import java.time.LocalDateTime;

/**
 * Facture émise à la sortie du parking.
 *
 * @param immatriculation plaque du véhicule
 * @param nomParking      parking quitté
 * @param heureEntree     horodatage d'entrée
 * @param heureSortie     horodatage de sortie
 * @param montant         montant total dû (en euros)
 */
public record Facture(String immatriculation, String nomParking,
                      LocalDateTime heureEntree, LocalDateTime heureSortie, double montant) {
}
