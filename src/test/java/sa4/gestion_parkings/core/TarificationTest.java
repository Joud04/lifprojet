package sa4.gestion_parkings.core;

import org.junit.jupiter.api.Test;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de la politique tarifaire : majorations, réductions et facturation.
 */
class TarificationTest {

    private static final ZoneId UTC = ZoneId.of("UTC");
    /** Mardi 10h00. */
    private static final Clock SEMAINE_JOUR = Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), UTC);
    /** Samedi 10h00. */
    private static final Clock WEEKEND_JOUR = Clock.fixed(Instant.parse("2026-03-14T10:00:00Z"), UTC);
    /** Mardi 22h00. */
    private static final Clock SEMAINE_NUIT = Clock.fixed(Instant.parse("2026-03-10T22:00:00Z"), UTC);

    private static final Vehicule NON_ABONNE = new Vehicule("AA111AA", false, 10.0);
    private static final Vehicule ABONNE = new Vehicule("BB222BB", true, 10.0);

    @Test
    void tarifDeBaseEnSemaineDeJour() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        assertEquals(10.0, tarification.tarifEntree(NON_ABONNE, 0.0), 1e-9);
    }

    @Test
    void majorationWeekend() {
        Tarification tarification = new Tarification(10.0, WEEKEND_JOUR);
        assertEquals(15.0, tarification.tarifEntree(NON_ABONNE, 0.0), 1e-9);
    }

    @Test
    void majorationNuit() {
        Tarification tarification = new Tarification(10.0, SEMAINE_NUIT);
        assertEquals(12.0, tarification.tarifEntree(NON_ABONNE, 0.0), 1e-9);
    }

    @Test
    void reductionAbonne() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        assertEquals(6.0, tarification.tarifEntree(ABONNE, 0.0), 1e-9);
    }

    @Test
    void majorationDeSaturationAuDelaDe75PourCent() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        assertEquals(12.5, tarification.tarifEntree(NON_ABONNE, 0.80), 1e-9);
        // Juste sous le seuil : pas de majoration
        assertEquals(10.0, tarification.tarifEntree(NON_ABONNE, 0.74), 1e-9);
    }

    @Test
    void cumulDesReglesAbonneWeekendSature() {
        Tarification tarification = new Tarification(10.0, WEEKEND_JOUR);
        // (10 + 5) * 0.6 * 1.25 = 11.25
        assertEquals(11.25, tarification.tarifEntree(ABONNE, 1.0), 1e-9);
    }

    @Test
    void leSurgePricingDoubleLeTarifPuisSeReinitialise() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        tarification.setMultiplicateurExceptionnel(2.0);
        assertEquals(20.0, tarification.tarifEntree(NON_ABONNE, 0.0), 1e-9);

        tarification.setMultiplicateurExceptionnel(1.0);
        assertEquals(10.0, tarification.tarifEntree(NON_ABONNE, 0.0), 1e-9);
    }

    @Test
    void unMultiplicateurNulOuNegatifEstRefuse() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        assertThrows(IllegalArgumentException.class,
                () -> tarification.setMultiplicateurExceptionnel(0.0));
        assertThrows(IllegalArgumentException.class,
                () -> tarification.setMultiplicateurExceptionnel(-2.0));
    }

    @Test
    void unTarifDeBaseNegatifEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new Tarification(-1.0));
    }

    @Test
    void touteHeureEntameeEstDue() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        LocalDateTime entree = LocalDateTime.of(2026, 3, 10, 10, 0);

        assertEquals(10.0, tarification.montantDu(10.0, entree, entree.plusMinutes(20)), 1e-9);
        assertEquals(10.0, tarification.montantDu(10.0, entree, entree.plusHours(1)), 1e-9);
        assertEquals(20.0, tarification.montantDu(10.0, entree, entree.plusMinutes(61)), 1e-9);
        assertEquals(30.0, tarification.montantDu(10.0, entree, entree.plusHours(3)), 1e-9);
    }

    @Test
    void uneDureeMinimaleDUneHeureEstFacturee() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        LocalDateTime entree = LocalDateTime.of(2026, 3, 10, 10, 0);
        assertEquals(10.0, tarification.montantDu(10.0, entree, entree), 1e-9);
    }

    @Test
    void uneSortieAvantLEntreeEstRefusee() {
        Tarification tarification = new Tarification(10.0, SEMAINE_JOUR);
        LocalDateTime entree = LocalDateTime.of(2026, 3, 10, 10, 0);
        assertThrows(IllegalArgumentException.class,
                () -> tarification.montantDu(10.0, entree, entree.minusMinutes(1)));
    }
}
