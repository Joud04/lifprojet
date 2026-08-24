package sa4.gestion_parkings.core;

import org.junit.jupiter.api.Test;
import sa4.gestion_parkings.core.negotiation.NegociationDynamique;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;

import java.util.OptionalDouble;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des stratégies de négociation tarifaire.
 */
class NegociationTest {

    @Test
    void accordImmediatSiLOffreCouvreLeTarif() {
        OptionalDouble accord = new NegociationStandard().negocier(10.0, 12.0);
        assertTrue(accord.isPresent());
        assertEquals(10.0, accord.getAsDouble(), 1e-9);
    }

    @Test
    void accordApresQuelquesToursQuandLesOffresConvergent() {
        // 10 € contre 9,5 € : convergence dès le deuxième tour
        OptionalDouble accord = new NegociationStandard().negocier(10.0, 9.5);
        assertTrue(accord.isPresent());
        assertTrue(accord.getAsDouble() < 10.0, "Le tarif conclu doit être inférieur au tarif initial");
        assertTrue(accord.getAsDouble() > 9.0);
    }

    @Test
    void echecQuandLEcartEstTropGrand() {
        // 1 € contre 10 € : inatteignable en 3 tours de ±5 %
        assertTrue(new NegociationStandard().negocier(10.0, 1.0).isEmpty());
    }

    @Test
    void leDernierTourDeConcessionEstPrisEnCompte() {
        // Après 3 tours : tarif 10*0.95^3 ≈ 8.574, offre 8*1.05^3 ≈ 9.261 -> accord
        OptionalDouble accord = new NegociationStandard().negocier(10.0, 8.0);
        assertTrue(accord.isPresent());
        assertEquals(10.0 * Math.pow(0.95, 3), accord.getAsDouble(), 1e-9);
    }

    @Test
    void unNombreDeToursInvalideEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new NegociationStandard(0));
    }

    @Test
    void laNegociationDynamiqueEstReproductibleAvecUneGraineFixe() {
        OptionalDouble premier = new NegociationDynamique(new Random(42)).negocier(10.0, 8.0);
        OptionalDouble second = new NegociationDynamique(new Random(42)).negocier(10.0, 8.0);

        assertEquals(premier.isPresent(), second.isPresent());
        if (premier.isPresent()) {
            assertEquals(premier.getAsDouble(), second.getAsDouble(), 1e-9);
        }
    }

    @Test
    void laNegociationDynamiqueNeConclutJamaisAuDessusDuTarifInitial() {
        for (long graine = 0; graine < 50; graine++) {
            OptionalDouble accord = new NegociationDynamique(new Random(graine)).negocier(10.0, 9.0);
            if (accord.isPresent()) {
                assertTrue(accord.getAsDouble() <= 10.0,
                        "Graine " + graine + " : tarif conclu au-dessus du tarif initial");
            }
        }
    }

    @Test
    void laNegociationDynamiqueAccordeUneRemiseQuandLOffreEstProche() {
        // Offre à 90 % du tarif : le bonus de remise garantit la convergence
        OptionalDouble accord = new NegociationDynamique(new Random(7)).negocier(10.0, 9.0);
        assertTrue(accord.isPresent());
        assertTrue(accord.getAsDouble() < 10.0);
    }
}
