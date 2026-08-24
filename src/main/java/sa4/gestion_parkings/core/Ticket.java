package sa4.gestion_parkings.core;

import java.time.LocalDateTime;

/**
 * Ticket délivré à l'entrée d'un parking. Immuable.
 *
 * @param immatriculation plaque du véhicule
 * @param idPlace         identifiant de la place attribuée
 * @param nomParking      parking émetteur
 * @param heureEntree     horodatage de l'entrée
 * @param tarifHoraire    tarif horaire négocié à l'entrée (en euros)
 */
public record Ticket(String immatriculation, int idPlace, String nomParking,
                     LocalDateTime heureEntree, double tarifHoraire) {
}
