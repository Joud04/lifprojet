package sa4.gestion_parkings.core.pricing;

import sa4.gestion_parkings.core.Vehicule;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Politique tarifaire d'un parking.
 * <ul>
 *     <li>majoration week-end : +5 €</li>
 *     <li>majoration nuit (20h-5h) : +2 €</li>
 *     <li>réduction abonné : -40 %</li>
 *     <li>majoration de saturation : +25 % dès 75 % d'occupation</li>
 * </ul>
 * L'horloge est injectée pour rendre la politique testable.
 */
public class Tarification {

    public static final double MAJORATION_WEEKEND = 5.0;
    public static final double MAJORATION_NUIT = 2.0;
    public static final double REDUCTION_ABONNE = 0.6;
    public static final double MAJORATION_SATURATION = 1.25;
    public static final double SEUIL_SATURATION = 0.75;
    private static final LocalTime DEBUT_NUIT = LocalTime.of(20, 0);
    private static final LocalTime FIN_NUIT = LocalTime.of(5, 0);

    private final double tarifHoraireBase;
    private final Clock horloge;
    /** Multiplicateur événementiel (ex. « surge pricing » x2), 1.0 par défaut. */
    private volatile double multiplicateurExceptionnel = 1.0;

    public Tarification(double tarifHoraireBase) {
        this(tarifHoraireBase, Clock.systemDefaultZone());
    }

    public Tarification(double tarifHoraireBase, Clock horloge) {
        if (tarifHoraireBase < 0) {
            throw new IllegalArgumentException("Le tarif de base ne peut pas être négatif");
        }
        this.tarifHoraireBase = tarifHoraireBase;
        this.horloge = horloge;
    }

    public double getTarifHoraireBase() {
        return tarifHoraireBase;
    }

    /**
     * Calcule le tarif horaire proposé à l'entrée, avant négociation.
     *
     * @param vehicule       véhicule entrant
     * @param tauxOccupation taux d'occupation actuel du parking, entre 0 et 1
     */
    public double tarifEntree(Vehicule vehicule, double tauxOccupation) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        double tarif = tarifHoraireBase;

        DayOfWeek jour = maintenant.getDayOfWeek();
        if (jour == DayOfWeek.SATURDAY || jour == DayOfWeek.SUNDAY) {
            tarif += MAJORATION_WEEKEND;
        }

        LocalTime heure = maintenant.toLocalTime();
        if (heure.isAfter(DEBUT_NUIT) || heure.isBefore(FIN_NUIT)) {
            tarif += MAJORATION_NUIT;
        }

        if (vehicule.isAbonne()) {
            tarif *= REDUCTION_ABONNE;
        }

        if (tauxOccupation >= SEUIL_SATURATION) {
            tarif *= MAJORATION_SATURATION;
        }

        return tarif * multiplicateurExceptionnel;
    }

    /**
     * Active un multiplicateur tarifaire événementiel (ex. heure de pointe x2).
     * Appliqué aux entrées suivantes jusqu'à réinitialisation à 1.0.
     */
    public void setMultiplicateurExceptionnel(double multiplicateur) {
        if (multiplicateur <= 0) {
            throw new IllegalArgumentException("Le multiplicateur doit être strictement positif");
        }
        this.multiplicateurExceptionnel = multiplicateur;
    }

    public double getMultiplicateurExceptionnel() {
        return multiplicateurExceptionnel;
    }

    /**
     * Calcule le montant dû à la sortie : tarif horaire négocié multiplié par la
     * durée de stationnement, toute heure entamée étant due (minimum une heure).
     */
    public double montantDu(double tarifHoraire, LocalDateTime entree, LocalDateTime sortie) {
        if (sortie.isBefore(entree)) {
            throw new IllegalArgumentException("L'heure de sortie précède l'heure d'entrée");
        }
        long minutes = Duration.between(entree, sortie).toMinutes();
        long heuresFacturees = Math.max(1, (minutes + 59) / 60);
        return heuresFacturees * tarifHoraire;
    }
}
