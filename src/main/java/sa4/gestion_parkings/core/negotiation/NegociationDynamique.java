package sa4.gestion_parkings.core.negotiation;

import java.util.OptionalDouble;
import java.util.Random;

/**
 * Négociation "dynamique" : le parking commence par consentir des remises
 * aléatoires (0 à 10 % par tour, bonus de 5 % si l'offre du véhicule est
 * proche de son tarif), puis une négociation standard conclut l'échange.
 * Le générateur aléatoire est injectable pour garantir des tests reproductibles.
 */
public class NegociationDynamique implements StrategieNegociation {

    public static final int TOURS_AJUSTEMENT = 2;
    public static final double REMISE_MAX_PAR_TOUR = 0.10;
    public static final double BONUS_OFFRE_PROCHE = 0.05;
    public static final double SEUIL_OFFRE_PROCHE = 0.9;

    private final Random alea;
    private final NegociationStandard phaseFinale;

    public NegociationDynamique() {
        this(new Random());
    }

    public NegociationDynamique(Random alea) {
        this.alea = alea;
        this.phaseFinale = new NegociationStandard();
    }

    @Override
    public OptionalDouble negocier(double tarifParking, double prixPropose) {
        double tarif = tarifParking;

        for (int tour = 0; tour < TOURS_AJUSTEMENT; tour++) {
            double remise = alea.nextDouble() * REMISE_MAX_PAR_TOUR;
            if (prixPropose >= tarif * SEUIL_OFFRE_PROCHE) {
                remise += BONUS_OFFRE_PROCHE;
            }
            tarif *= (1 - remise);
        }

        return phaseFinale.negocier(tarif, prixPropose);
    }
}
