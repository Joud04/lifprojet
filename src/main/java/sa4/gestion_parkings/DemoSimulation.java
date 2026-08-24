package sa4.gestion_parkings;

import sa4.gestion_parkings.core.ChargeurVehicules;
import sa4.gestion_parkings.core.Facture;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.ResultatEntree;
import sa4.gestion_parkings.core.TypePlace;
import sa4.gestion_parkings.core.Vehicule;
import sa4.gestion_parkings.core.negotiation.NegociationDynamique;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Démonstration console du moteur de parking, sans interface graphique :
 * chargement des véhicules, attribution des places, négociation tarifaire
 * (standard sur P1, dynamique sur P2), affichage des grilles d'occupation
 * puis sorties avec facturation.
 *
 * <p>Exécution : {@code java -cp target/classes sa4.gestion_parkings.DemoSimulation}</p>
 */
public final class DemoSimulation {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 8, 24, 9, 0);

    private DemoSimulation() {
    }

    public static void main(String[] args) {
        // La démonstration imprime sa propre trace : on coupe le bruit des logs INFO.
        Logger.getLogger("sa4.gestion_parkings").setLevel(Level.WARNING);

        titre("1. CHARGEMENT DES VEHICULES (vehicules.txt)");
        List<Vehicule> vehicules = ChargeurVehicules.depuisRessource("/data/vehicules.txt");
        System.out.printf("%d vehicules charges depuis le fichier embarque.%n", vehicules.size());
        vehicules.stream().limit(5).forEach(v -> System.out.println("  - " + v));
        System.out.println("  ... (" + Math.max(0, vehicules.size() - 5) + " autres)");

        // Deux parkings 4x6 : P1 negociation standard, P2 negociation dynamique
        // (graine fixe pour une demonstration reproductible).
        Parking p1 = Parking.creerParDefaut("P1 - Centre", 4, 6,
                new NegociationStandard(), new Tarification(10.0));
        Parking p2 = Parking.creerParDefaut("P2 - Peripherie", 4, 6,
                new NegociationDynamique(new Random(42)), new Tarification(7.0));
        List<Parking> parkings = List.of(p1, p2);

        titre("2. ENTREES : ALLOCATION + NEGOCIATION (P1 standard / P2 dynamique)");
        List<String> stationnes = new ArrayList<>();
        int aTraiter = Math.min(18, vehicules.size());
        for (Vehicule vehicule : vehicules.subList(0, aTraiter)) {
            traiterArrivee(vehicule, parkings, stationnes);
        }

        // Quelques vehicules a besoins specifiques pour illustrer les places typees.
        titre("3. VEHICULES A BESOINS SPECIFIQUES (PMR, electrique, VIP)");
        traiterArrivee(new Vehicule("PMR001AA", false, 12.0, TypePlace.HANDICAPE), parkings, stationnes);
        traiterArrivee(new Vehicule("ELEC01BB", true, 9.0, TypePlace.ELECTRIQUE), parkings, stationnes);
        traiterArrivee(new Vehicule("ELEC02CC", false, 11.0, TypePlace.ELECTRIQUE), parkings, stationnes);
        traiterArrivee(new Vehicule("VIP001DD", true, 15.0, TypePlace.VIP), parkings, stationnes);

        titre("4. GRILLES D'OCCUPATION");
        parkings.forEach(DemoSimulation::afficherGrille);

        titre("5. SORTIES ET FACTURATION");
        // Sorties echelonnees : 45 min, 2 h, 3 h 10.
        long[] dureesMinutes = {45, 120, 190};
        for (int i = 0; i < dureesMinutes.length && i < stationnes.size(); i++) {
            String plaque = stationnes.get(i);
            LocalDateTime sortie = DEBUT.plusMinutes(dureesMinutes[i]);
            for (Parking parking : parkings) {
                Optional<Facture> facture = parking.sortir(plaque, sortie);
                if (facture.isPresent()) {
                    System.out.printf(Locale.FRANCE,
                            "  %s quitte %s apres %dh%02d -> facture %.2f EUR%n",
                            plaque, parking.getNom(),
                            dureesMinutes[i] / 60, dureesMinutes[i] % 60,
                            facture.get().montant());
                    break;
                }
            }
        }
        // Cas d'erreur : plaque inconnue.
        boolean inconnue = parkings.stream()
                .allMatch(p -> p.sortir("ZZ999ZZ", DEBUT.plusHours(1)).isEmpty());
        System.out.println("  Sortie plaque inconnue ZZ999ZZ refusee : " + inconnue);

        titre("6. BILAN");
        for (Parking parking : parkings) {
            System.out.printf(Locale.FRANCE,
                    "  %-16s : %2d/%2d places occupees (%3.0f %%) | %d entrees, %d sorties, %d refus | revenus %.2f EUR%n",
                    parking.getNom(), parking.getNbrPlacesOccupees(), parking.getNbrPlaces(),
                    parking.getTauxOccupation() * 100, parking.getTotalEntrees(),
                    parking.getTotalSorties(), parking.getTotalRefus(), parking.getRevenusTotaux());
        }
    }

    /** Routage identique a l'interface : parking le moins charge d'abord. */
    private static void traiterArrivee(Vehicule vehicule, List<Parking> parkings,
                                       List<String> stationnes) {
        List<Parking> parOccupation = parkings.stream()
                .sorted(Comparator.comparingDouble(Parking::getTauxOccupation))
                .toList();
        for (Parking parking : parOccupation) {
            ResultatEntree resultat = parking.entrer(vehicule, DEBUT);
            if (resultat.estAccepte()) {
                var ticket = resultat.ticket().orElseThrow();
                System.out.printf(Locale.FRANCE,
                        "  [OK]    %-9s -> %-16s place %2d au tarif negocie de %5.2f EUR/h%s%n",
                        vehicule.getImmatriculation(), parking.getNom(), ticket.idPlace(),
                        ticket.tarifHoraire(),
                        vehicule.getBesoinPlace() != TypePlace.STANDARD
                                ? " (besoin " + vehicule.getBesoinPlace().getLibelle() + ")" : "");
                stationnes.add(vehicule.getImmatriculation());
                return;
            }
            if (resultat.statut() == ResultatEntree.Statut.DEJA_STATIONNE) {
                System.out.printf("  [REFUS] %-9s deja stationne%n", vehicule.getImmatriculation());
                return;
            }
        }
        System.out.printf("  [REFUS] %-9s : parkings pleins ou negociation echouee (offre %.2f EUR)%n",
                vehicule.getImmatriculation(), vehicule.getPrixPropose());
    }

    /**
     * Grille ASCII : place libre = initiale du type en minuscule (. standard),
     * place occupee = initiale en majuscule entre crochets.
     */
    private static void afficherGrille(Parking parking) {
        System.out.println();
        System.out.printf("  %s - %d/%d occupees%n", parking.getNom(),
                parking.getNbrPlacesOccupees(), parking.getNbrPlaces());
        int rangees = parking.etatDesPlaces().stream()
                .mapToInt(Parking.EtatPlace::rangee).max().orElse(0) + 1;
        int colonnes = parking.etatDesPlaces().stream()
                .mapToInt(Parking.EtatPlace::colonne).max().orElse(0) + 1;
        String[][] cellules = new String[rangees][colonnes];
        for (Parking.EtatPlace place : parking.etatDesPlaces()) {
            String symbole = switch (place.type()) {
                case STANDARD -> place.occupee() ? "X" : ".";
                case VIP -> place.occupee() ? "V" : "v";
                case HANDICAPE -> place.occupee() ? "H" : "h";
                case ELECTRIQUE -> place.occupee() ? "E" : "e";
            };
            cellules[place.rangee()][place.colonne()] = symbole;
        }
        System.out.println("    (entree en haut a gauche ; minuscule/. = libre, majuscule = occupee)");
        for (String[] rangee : cellules) {
            StringBuilder ligne = new StringBuilder("    ");
            for (String cellule : rangee) {
                ligne.append('[').append(cellule).append(']').append(' ');
            }
            System.out.println(ligne);
        }
    }

    private static void titre(String texte) {
        System.out.println();
        System.out.println("======================================================================");
        System.out.println("  " + texte);
        System.out.println("======================================================================");
    }
}
