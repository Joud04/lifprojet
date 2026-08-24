package sa4.gestion_parkings.core;

import sa4.gestion_parkings.core.negotiation.StrategieNegociation;
import sa4.gestion_parkings.core.pricing.Tarification;
import sa4.gestion_parkings.core.strategy.PlusProcheStrategy;
import sa4.gestion_parkings.core.strategy.StrategieAllocation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Logger;

/**
 * Parking intelligent : attribution de places typées (standard, VIP, handicapé,
 * électrique), négociation tarifaire à l'entrée et facturation à la sortie.
 *
 * <p>Toutes les opérations de mutation sont protégées par un verrou unique,
 * ce qui rend la classe sûre vis-à-vis d'entrées/sorties concurrentes.
 * L'interface graphique ne reçoit que des instantanés immuables
 * ({@link EtatPlace}) : elle ne peut pas corrompre l'état interne.</p>
 */
public class Parking {

    private static final Logger LOGGER = Logger.getLogger(Parking.class.getName());

    /** Instantané immuable d'une place, destiné à l'affichage. */
    public record EtatPlace(int id, int rangee, int colonne, TypePlace type,
                            boolean occupee, String immatriculation) {
    }

    private final String nom;
    private final List<Slot> places;
    private final Map<String, Ticket> ticketsActifs = new HashMap<>();
    private final Map<String, Integer> placeParPlaque = new HashMap<>();
    private final StrategieAllocation allocation;
    private final StrategieNegociation negociation;
    private final Tarification tarification;
    private final ReentrantLock verrou = new ReentrantLock(true);

    // Statistiques cumulées (protégées par le verrou)
    private long totalEntrees;
    private long totalSorties;
    private long totalRefus;
    private double revenusTotaux;

    public Parking(String nom, List<Slot> places, StrategieAllocation allocation,
                   StrategieNegociation negociation, Tarification tarification) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du parking ne peut pas être vide");
        }
        if (places == null || places.isEmpty()) {
            throw new IllegalArgumentException("Un parking doit avoir au moins une place");
        }
        this.nom = nom;
        this.places = List.copyOf(places);
        this.allocation = allocation == null ? new PlusProcheStrategy() : allocation;
        this.negociation = negociation;
        this.tarification = tarification;
    }

    /**
     * Fabrique un parking rectangulaire avec une répartition de places par défaut :
     * en rangée 0 (au plus près de l'entrée), deux places handicapées puis deux
     * places VIP en bout de rangée ; en rangée 1, deux places électriques ;
     * toutes les autres places sont standard.
     */
    public static Parking creerParDefaut(String nom, int rangees, int colonnes,
                                         StrategieNegociation negociation, Tarification tarification) {
        if (rangees < 2 || colonnes < 4) {
            throw new IllegalArgumentException("Dimensions minimales : 2 rangées et 4 colonnes");
        }
        List<Slot> places = new ArrayList<>();
        int id = 0;
        for (int r = 0; r < rangees; r++) {
            for (int c = 0; c < colonnes; c++) {
                TypePlace type = TypePlace.STANDARD;
                if (r == 0 && c < 2) {
                    type = TypePlace.HANDICAPE;
                } else if (r == 0 && c >= colonnes - 2) {
                    type = TypePlace.VIP;
                } else if (r == 1 && c < 2) {
                    type = TypePlace.ELECTRIQUE;
                }
                places.add(new Slot(id++, r, c, type));
            }
        }
        return new Parking(nom, places, new PlusProcheStrategy(), negociation, tarification);
    }

    public String getNom() {
        return nom;
    }

    public Tarification getTarification() {
        return tarification;
    }

    /**
     * Tente de faire entrer un véhicule : négociation du tarif puis attribution
     * d'une place compatible. Atomique vis-à-vis des autres entrées/sorties.
     */
    public ResultatEntree entrer(Vehicule vehicule, LocalDateTime heure) {
        verrou.lock();
        try {
            if (ticketsActifs.containsKey(vehicule.getImmatriculation())) {
                LOGGER.warning(() -> "Le véhicule " + vehicule.getImmatriculation()
                        + " est déjà stationné dans " + nom);
                return ResultatEntree.refuse(ResultatEntree.Statut.DEJA_STATIONNE);
            }

            Optional<Slot> placeChoisie = choisirPlaceCompatible(vehicule);
            if (placeChoisie.isEmpty()) {
                totalRefus++;
                LOGGER.info(() -> "Parking " + nom + " plein pour le véhicule "
                        + vehicule.getImmatriculation());
                return ResultatEntree.refuse(ResultatEntree.Statut.PARKING_PLEIN);
            }

            double tarifDemande = tarification.tarifEntree(vehicule, getTauxOccupation());
            OptionalDouble tarifConvenu = negociation.negocier(tarifDemande, vehicule.getPrixPropose());
            if (tarifConvenu.isEmpty()) {
                totalRefus++;
                LOGGER.info(() -> "Négociation échouée pour le véhicule "
                        + vehicule.getImmatriculation() + " dans " + nom);
                return ResultatEntree.refuse(ResultatEntree.Statut.NEGOCIATION_ECHOUEE);
            }

            Slot place = placeChoisie.get();
            place.occuper(vehicule.getImmatriculation());
            Ticket ticket = new Ticket(vehicule.getImmatriculation(), place.getId(), nom,
                    heure, tarifConvenu.getAsDouble());
            ticketsActifs.put(vehicule.getImmatriculation(), ticket);
            placeParPlaque.put(vehicule.getImmatriculation(), place.getId());
            totalEntrees++;

            LOGGER.info(() -> "Le véhicule " + vehicule.getImmatriculation() + " se gare place "
                    + place.getId() + " (" + place.getType().getLibelle() + ") dans " + nom
                    + " au tarif de " + String.format("%.2f", tarifConvenu.getAsDouble()) + " €/h");
            return ResultatEntree.accepte(ticket);
        } finally {
            verrou.unlock();
        }
    }

    /**
     * Fait sortir un véhicule : libère sa place et émet la facture.
     *
     * @return la facture, ou vide si la plaque est inconnue
     */
    public Optional<Facture> sortir(String immatriculation, LocalDateTime heure) {
        String plaque = normaliser(immatriculation);
        verrou.lock();
        try {
            Ticket ticket = ticketsActifs.remove(plaque);
            if (ticket == null) {
                LOGGER.warning(() -> "Sortie refusée : plaque inconnue " + plaque + " dans " + nom);
                return Optional.empty();
            }
            Integer idPlace = placeParPlaque.remove(plaque);
            if (idPlace != null) {
                places.get(idPlace).liberer();
            }
            double montant = tarification.montantDu(ticket.tarifHoraire(), ticket.heureEntree(), heure);
            revenusTotaux += montant;
            totalSorties++;

            LOGGER.info(() -> "Le véhicule " + plaque + " quitte " + nom
                    + " ; montant facturé : " + String.format("%.2f", montant) + " €");
            return Optional.of(new Facture(plaque, nom, ticket.heureEntree(), heure, montant));
        } finally {
            verrou.unlock();
        }
    }

    /** Recherche la place occupée par une plaque donnée. */
    public Optional<EtatPlace> rechercherParPlaque(String immatriculation) {
        String plaque = normaliser(immatriculation);
        verrou.lock();
        try {
            Integer idPlace = placeParPlaque.get(plaque);
            if (idPlace == null) {
                return Optional.empty();
            }
            return Optional.of(instantane(places.get(idPlace)));
        } finally {
            verrou.unlock();
        }
    }

    public Optional<Ticket> ticketDe(String immatriculation) {
        verrou.lock();
        try {
            return Optional.ofNullable(ticketsActifs.get(normaliser(immatriculation)));
        } finally {
            verrou.unlock();
        }
    }

    /** Instantané immuable de toutes les places, pour l'affichage. */
    public List<EtatPlace> etatDesPlaces() {
        verrou.lock();
        try {
            return places.stream().map(this::instantane).toList();
        } finally {
            verrou.unlock();
        }
    }

    public int getNbrPlaces() {
        return places.size();
    }

    public int getNbrPlacesOccupees() {
        verrou.lock();
        try {
            return ticketsActifs.size();
        } finally {
            verrou.unlock();
        }
    }

    public int getNbrPlacesLibres() {
        return getNbrPlaces() - getNbrPlacesOccupees();
    }

    public double getTauxOccupation() {
        return getNbrPlacesOccupees() / (double) getNbrPlaces();
    }

    public boolean isPlaceDisponible() {
        return getNbrPlacesLibres() > 0;
    }

    public long getTotalEntrees() {
        verrou.lock();
        try {
            return totalEntrees;
        } finally {
            verrou.unlock();
        }
    }

    public long getTotalSorties() {
        verrou.lock();
        try {
            return totalSorties;
        } finally {
            verrou.unlock();
        }
    }

    public long getTotalRefus() {
        verrou.lock();
        try {
            return totalRefus;
        } finally {
            verrou.unlock();
        }
    }

    public double getRevenusTotaux() {
        verrou.lock();
        try {
            return revenusTotaux;
        } finally {
            verrou.unlock();
        }
    }

    /**
     * Règles de compatibilité type de place / besoin du véhicule :
     * les places handicapées, VIP et électriques sont réservées aux véhicules
     * qui en ont l'usage ; ces véhicules peuvent se rabattre sur une place
     * standard si leur type préféré est complet.
     */
    private Optional<Slot> choisirPlaceCompatible(Vehicule vehicule) {
        TypePlace prefere = vehicule.getBesoinPlace();
        List<Slot> candidates = placesLibresDeType(prefere);
        if (candidates.isEmpty() && prefere != TypePlace.STANDARD) {
            candidates = placesLibresDeType(TypePlace.STANDARD);
        }
        return candidates.isEmpty()
                ? Optional.empty()
                : allocation.choisirPlace(candidates, vehicule);
    }

    private List<Slot> placesLibresDeType(TypePlace type) {
        return places.stream()
                .filter(p -> !p.isOccupied() && p.getType() == type)
                .toList();
    }

    private EtatPlace instantane(Slot place) {
        return new EtatPlace(place.getId(), place.getRangee(), place.getColonne(),
                place.getType(), place.isOccupied(), place.getImmatriculationOccupant());
    }

    private static String normaliser(String immatriculation) {
        return immatriculation == null ? "" : immatriculation.trim().toUpperCase();
    }
}
