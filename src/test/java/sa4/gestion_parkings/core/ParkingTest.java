package sa4.gestion_parkings.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests d'allocation, de libération et de recherche sur le parking.
 */
class ParkingTest {

    /** Mardi 10h : ni week-end ni nuit, pour des tarifs prévisibles. */
    static final Clock HORLOGE_FIXE = Clock.fixed(
            Instant.parse("2026-03-10T10:00:00Z"), ZoneId.of("UTC"));
    static final LocalDateTime ENTREE = LocalDateTime.of(2026, 3, 10, 10, 0);

    private Parking parking;

    @BeforeEach
    void creerParking() {
        parking = Parking.creerParDefaut("Test", 4, 5,
                new NegociationStandard(), new Tarification(8.0, HORLOGE_FIXE));
    }

    private static Vehicule vehiculeGenereux(String plaque) {
        return new Vehicule(plaque, false, 100.0);
    }

    @Test
    void uneEntreeOccupeUnePlaceEtDelivreUnTicket() {
        ResultatEntree resultat = parking.entrer(vehiculeGenereux("AA111AA"), ENTREE);

        assertTrue(resultat.estAccepte());
        assertEquals(1, parking.getNbrPlacesOccupees());
        Ticket ticket = resultat.ticket().orElseThrow();
        assertEquals("AA111AA", ticket.immatriculation());
        assertEquals("Test", ticket.nomParking());
    }

    @Test
    void laStrategieParDefautChoisitLaPlaceStandardLaPlusProcheDeLEntree() {
        ResultatEntree resultat = parking.entrer(vehiculeGenereux("AA111AA"), ENTREE);

        int idPlace = resultat.ticket().orElseThrow().idPlace();
        Parking.EtatPlace place = parking.etatDesPlaces().get(idPlace);
        // Rangée 0 : colonnes 0-1 handicapées, 3-4 VIP -> la place standard
        // la plus proche est la colonne 2 de la rangée 0.
        assertEquals(TypePlace.STANDARD, place.type());
        assertEquals(0, place.rangee());
        assertEquals(2, place.colonne());
    }

    @Test
    void lesPlacesReserveesNeSontPasDonneesAuxVehiculesStandard() {
        // 20 places dont 2 handicapées, 2 VIP, 2 électriques = 14 standard
        for (int i = 0; i < 14; i++) {
            assertTrue(parking.entrer(vehiculeGenereux("ST" + i), ENTREE).estAccepte());
        }
        ResultatEntree refus = parking.entrer(vehiculeGenereux("ST99"), ENTREE);

        assertEquals(ResultatEntree.Statut.PARKING_PLEIN, refus.statut());
        assertEquals(14, parking.getNbrPlacesOccupees());
    }

    @Test
    void unVehiculeHandicapeObtientUnePlaceHandicapeeEnPriorite() {
        Vehicule pmr = new Vehicule("HH111HH", false, 100.0, TypePlace.HANDICAPE);
        ResultatEntree resultat = parking.entrer(pmr, ENTREE);

        int idPlace = resultat.ticket().orElseThrow().idPlace();
        assertEquals(TypePlace.HANDICAPE, parking.etatDesPlaces().get(idPlace).type());
    }

    @Test
    void unVehiculeElectriqueSeRabatSurUnePlaceStandardSiLesBornesSontPrises() {
        assertTrue(parking.entrer(new Vehicule("EL1", false, 100.0, TypePlace.ELECTRIQUE), ENTREE).estAccepte());
        assertTrue(parking.entrer(new Vehicule("EL2", false, 100.0, TypePlace.ELECTRIQUE), ENTREE).estAccepte());

        ResultatEntree troisieme = parking.entrer(
                new Vehicule("EL3", false, 100.0, TypePlace.ELECTRIQUE), ENTREE);

        assertTrue(troisieme.estAccepte());
        int idPlace = troisieme.ticket().orElseThrow().idPlace();
        assertEquals(TypePlace.STANDARD, parking.etatDesPlaces().get(idPlace).type());
    }

    @Test
    void unVehiculeDejaStationneEstRefuse() {
        parking.entrer(vehiculeGenereux("AA111AA"), ENTREE);
        ResultatEntree doublon = parking.entrer(vehiculeGenereux("AA111AA"), ENTREE);

        assertEquals(ResultatEntree.Statut.DEJA_STATIONNE, doublon.statut());
        assertEquals(1, parking.getNbrPlacesOccupees());
    }

    @Test
    void uneNegociationImpossibleEstRefusee() {
        // Offre 1 € contre un tarif de 8 € : inatteignable en 3 tours de ±5 %
        Vehicule radin = new Vehicule("RA111DI", false, 1.0);
        ResultatEntree resultat = parking.entrer(radin, ENTREE);

        assertEquals(ResultatEntree.Statut.NEGOCIATION_ECHOUEE, resultat.statut());
        assertEquals(0, parking.getNbrPlacesOccupees());
    }

    @Test
    void laSortieLibereLaPlaceEtEmetUneFacture() {
        parking.entrer(vehiculeGenereux("AA111AA"), ENTREE);

        Optional<Facture> facture = parking.sortir("AA111AA", ENTREE.plusHours(2));

        assertTrue(facture.isPresent());
        assertEquals(0, parking.getNbrPlacesOccupees());
        assertTrue(facture.get().montant() > 0);
        assertTrue(parking.rechercherParPlaque("AA111AA").isEmpty());
    }

    @Test
    void laSortieDUnePlaqueInconnueEstRefusee() {
        assertTrue(parking.sortir("ZZ999ZZ", ENTREE).isEmpty());
    }

    @Test
    void laRechercheParPlaqueTrouveLaPlaceOccupee() {
        int idPlace = parking.entrer(vehiculeGenereux("bb222bb"), ENTREE)
                .ticket().orElseThrow().idPlace();

        // Recherche insensible à la casse et aux espaces
        Optional<Parking.EtatPlace> trouve = parking.rechercherParPlaque("  bb222bb ");

        assertTrue(trouve.isPresent());
        assertEquals(idPlace, trouve.get().id());
        assertEquals("BB222BB", trouve.get().immatriculation());
    }

    @Test
    void lEtatResteCoherentApresUneBoucleDEntreesEtSorties() {
        for (int cycle = 0; cycle < 5; cycle++) {
            for (int i = 0; i < 10; i++) {
                assertTrue(parking.entrer(vehiculeGenereux("CY" + i), ENTREE).estAccepte());
            }
            for (int i = 0; i < 10; i++) {
                assertTrue(parking.sortir("CY" + i, ENTREE.plusHours(1)).isPresent());
            }
        }

        assertEquals(0, parking.getNbrPlacesOccupees());
        assertEquals(50, parking.getTotalEntrees());
        assertEquals(50, parking.getTotalSorties());
        List<Parking.EtatPlace> places = parking.etatDesPlaces();
        assertFalse(places.stream().anyMatch(Parking.EtatPlace::occupee),
                "Aucune place ne doit rester marquée occupée");
    }
}
