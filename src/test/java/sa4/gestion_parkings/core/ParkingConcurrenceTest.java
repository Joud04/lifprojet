package sa4.gestion_parkings.core;

import org.junit.jupiter.api.Test;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de sûreté du parking sous accès concurrent : pas de double
 * attribution de place ni de sur-réservation quand plus de véhicules
 * que de places se présentent simultanément.
 */
class ParkingConcurrenceTest {

    private static final LocalDateTime ENTREE = ParkingTest.ENTREE;

    private Parking nouveauParking() {
        // 4x5 = 20 places dont 14 standard
        return Parking.creerParDefaut("Concurrent", 4, 5,
                new NegociationStandard(), new Tarification(8.0, ParkingTest.HORLOGE_FIXE));
    }

    @Test
    void aucuneSurReservationQuandPlusDeVehiculesQueDePlaces() throws InterruptedException {
        Parking parking = nouveauParking();
        int nbVehicules = 50; // pour 14 places standard
        ExecutorService executeur = Executors.newFixedThreadPool(16);
        CountDownLatch depart = new CountDownLatch(1);
        CountDownLatch arrivee = new CountDownLatch(nbVehicules);
        AtomicInteger acceptes = new AtomicInteger();

        for (int i = 0; i < nbVehicules; i++) {
            String plaque = "CC" + i;
            executeur.submit(() -> {
                try {
                    depart.await();
                    if (parking.entrer(new Vehicule(plaque, false, 100.0), ENTREE).estAccepte()) {
                        acceptes.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    arrivee.countDown();
                }
            });
        }
        depart.countDown();
        assertTrue(arrivee.await(30, TimeUnit.SECONDS), "Les entrées doivent se terminer");
        executeur.shutdown();

        assertEquals(14, acceptes.get(), "Exactement le nombre de places standard doit être accepté");
        assertEquals(14, parking.getNbrPlacesOccupees());
        assertEquals(nbVehicules - 14, parking.getTotalRefus());
    }

    @Test
    void chaquePlaceNEstAttribueeQuAUnSeulVehicule() throws InterruptedException {
        Parking parking = nouveauParking();
        int nbVehicules = 14;
        ExecutorService executeur = Executors.newFixedThreadPool(nbVehicules);
        CountDownLatch depart = new CountDownLatch(1);
        CountDownLatch arrivee = new CountDownLatch(nbVehicules);
        List<Integer> placesAttribuees = new java.util.concurrent.CopyOnWriteArrayList<>();

        for (int i = 0; i < nbVehicules; i++) {
            String plaque = "DD" + i;
            executeur.submit(() -> {
                try {
                    depart.await();
                    parking.entrer(new Vehicule(plaque, false, 100.0), ENTREE)
                            .ticket().ifPresent(t -> placesAttribuees.add(t.idPlace()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    arrivee.countDown();
                }
            });
        }
        depart.countDown();
        assertTrue(arrivee.await(30, TimeUnit.SECONDS));
        executeur.shutdown();

        assertEquals(nbVehicules, placesAttribuees.size());
        assertEquals(nbVehicules, placesAttribuees.stream().collect(Collectors.toSet()).size(),
                "Deux véhicules ne peuvent pas partager la même place");
    }

    @Test
    void entreesEtSortiesSimultaneesLaissentUnEtatCoherent() throws InterruptedException {
        Parking parking = nouveauParking();
        int nbCycles = 30;
        ExecutorService executeur = Executors.newFixedThreadPool(8);
        CountDownLatch fini = new CountDownLatch(nbCycles);

        for (int i = 0; i < nbCycles; i++) {
            String plaque = "EE" + i;
            executeur.submit(() -> {
                try {
                    ResultatEntree entree = parking.entrer(new Vehicule(plaque, false, 100.0), ENTREE);
                    if (entree.estAccepte()) {
                        parking.sortir(plaque, ENTREE.plusHours(1));
                    }
                } finally {
                    fini.countDown();
                }
            });
        }
        assertTrue(fini.await(30, TimeUnit.SECONDS));
        executeur.shutdown();

        assertEquals(0, parking.getNbrPlacesOccupees(), "Tout le monde est sorti");
        assertEquals(parking.getTotalEntrees(), parking.getTotalSorties());
        assertTrue(parking.etatDesPlaces().stream().noneMatch(Parking.EtatPlace::occupee));
    }
}
