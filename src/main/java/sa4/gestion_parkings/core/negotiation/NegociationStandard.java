package sa4.gestion_parkings.core.negotiation;

import java.util.OptionalDouble;

/**
 * Négociation déterministe en tours alternés : à chaque tour le parking
 * baisse son tarif de 5 % et le véhicule relève son offre de 5 %,
 * jusqu'à accord ou épuisement du nombre de tours.
 */
public class NegociationStandard implements StrategieNegociation {

    public static final int MAX_TOURS_DEFAUT = 3;
    public static final double TAUX_BAISSE_PARKING = 0.95;
    public static final double TAUX_HAUSSE_VEHICULE = 1.05;

    private final int maxTours;

    public NegociationStandard() {
        this(MAX_TOURS_DEFAUT);
    }

    public NegociationStandard(int maxTours) {
        if (maxTours < 1) {
            throw new IllegalArgumentException("Il faut au moins un tour de négociation");
        }
        this.maxTours = maxTours;
    }

    @Override
    public OptionalDouble negocier(double tarifParking, double prixPropose) {
        double tarif = tarifParking;
        double offre = prixPropose;

        for (int tour = 0; tour < maxTours; tour++) {
            if (offre >= tarif) {
                return OptionalDouble.of(tarif);
            }
            tarif *= TAUX_BAISSE_PARKING;
            offre *= TAUX_HAUSSE_VEHICULE;
        }
        return offre >= tarif ? OptionalDouble.of(tarif) : OptionalDouble.empty();
    }
}
