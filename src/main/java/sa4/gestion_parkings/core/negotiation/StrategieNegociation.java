package sa4.gestion_parkings.core.negotiation;

import java.util.OptionalDouble;

/**
 * Stratégie de négociation tarifaire entre un parking et un véhicule.
 * Unifie les anciens NegociationManager et NegociationManager2.
 */
public interface StrategieNegociation {

    /**
     * Négocie un tarif horaire à partir de l'offre du parking et de celle du véhicule.
     *
     * @param tarifParking tarif horaire initial demandé par le parking
     * @param prixPropose  prix initialement proposé par le véhicule
     * @return le tarif convenu, ou vide si la négociation échoue
     */
    OptionalDouble negocier(double tarifParking, double prixPropose);
}
