package sa4.gestion_parkings;

import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Logger;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.util.List;
import java.util.ArrayList;
import javafx.scene.paint.Color;
import static sa4.gestion_parkings.SimulationParking.PARKING_COLS;
import static sa4.gestion_parkings.SimulationParking.SLOT_WIDTH;
import static sa4.gestion_parkings.SimulationParking.SLOT_MARGIN;
import static sa4.gestion_parkings.SimulationParking.SLOT_HEIGHT;


public class Parking {
    private static final Logger LOGGER = Logger.getLogger(Parking.class.getName());
    private static FileHandler fileHandler;
    private final int x, y;
    private final Semaphore placesSemaphore;
    private final Lock placesLock = new ReentrantLock();
    private final List<Long> tempPlace = new ArrayList<>();
    private final List<Boolean> placesOccupe = new ArrayList<>();
    private final IStrategy strategy;
    private final int nbrPlaces;
    private final Main gui;
    private final int syncStrategy;
    private final String nom; // Ajoute un champ nom
    private final List<double[]> emplacements;
    private final double preferenceFactor;

    public Parking(String nom, int nbrPlaces, int x, int y, IStrategy strategy, Main giu, int syncStrategy, double preferenceFactor) {
        try {
            if (fileHandler == null) {
                fileHandler = new FileHandler("../app.log", false);
                fileHandler.setFormatter(new SimpleFormatter());
                LOGGER.addHandler(fileHandler);
            }
            LOGGER.info("Fichier de journalisation configuré avec succès");
        } catch (Exception e) {
            LOGGER.severe("Échec de la configuration du fichier de journalisation : " + e.getMessage());
            System.exit(1);
        }

        this.placesSemaphore = new Semaphore(nbrPlaces, true);
        this.syncStrategy = syncStrategy;
        this.strategy = strategy;
        this.nbrPlaces = nbrPlaces;
        this.gui = giu;
        this.x = x;
        this.y = y;
        this.nom = nom;
        this.emplacements = new ArrayList<>();
        this.preferenceFactor = preferenceFactor;

        // Initialisation des places de parking
        for (int i = 0; i < nbrPlaces; i++) {
            int row = i / SimulationParking.PARKING_COLS;
            int col = i % SimulationParking.PARKING_COLS;

            // Ignorer les colonnes centrales pour créer une allée
            if (col == SimulationParking.PARKING_COLS / 2 || col == (SimulationParking.PARKING_COLS / 2) - 1) {
                continue; // Sauter ces colonnes pour créer l'allée centrale
            }

            double emplacementX = x + col * (SimulationParking.SLOT_WIDTH + SimulationParking.SLOT_MARGIN);
            double emplacementY = y + row * (SimulationParking.SLOT_HEIGHT + SimulationParking.SLOT_MARGIN);

            emplacements.add(new double[]{emplacementX, emplacementY});
            placesOccupe.add(false);
        }
    }
    public synchronized double[] getEmplacementLibre() {
        for (int i = 0; i < placesOccupe.size(); i++) {
            if (!placesOccupe.get(i)) { // Vérifie si la place est libre
                placesOccupe.set(i, true); // Marque la place comme occupée

                int row = i / SimulationParking.PARKING_COLS; // Ligne
                int col = i % SimulationParking.PARKING_COLS; // Colonne

                // Calcul précis de la position du slot
                double emplacementX = x + col * (SimulationParking.SLOT_WIDTH + SimulationParking.SLOT_MARGIN);
                double emplacementY = y + row * (SimulationParking.SLOT_HEIGHT + SimulationParking.SLOT_MARGIN);

                return new double[]{emplacementX, emplacementY};
            }
        }
        return null; // Aucun emplacement libre trouvé
    }



    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public double getPreferenceFactor() {
        return preferenceFactor;
    }

    // Méthode pour vérifier s'il y a des places disponibles
    public boolean isPlaceDisponible() {
        LOGGER.info("Vérification des places disponibles dans le parking " + nom);
        for (boolean place : placesOccupe) {
            if (!place) {
                LOGGER.info("Une place est disponible dans le parking " + nom);
                return true;
            }
        }
        LOGGER.info("Aucune place disponible dans le parking " + nom);
        return false;
    }



    // Méthode pour stationner un véhicule
    public void stationner(Vehicule vehicule) {
        LOGGER.info("Le véhicule " + vehicule.getRegistration() + " essaie de stationner dans le parking " + nom);

        try {
            if (syncStrategy == 1) placesSemaphore.acquire(); // Empêche d'autres véhicules d'entrer
            else if (syncStrategy == 2) placesLock.lock();

            for (int i = 0; i < nbrPlaces; i++) {
                if (!placesOccupe.get(i)) { // Trouve une place libre
                    placesOccupe.set(i, true); // Marque la place comme occupée
                    LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() +
                            " s'est garé à la place " + i + " dans le parking " + nom);

                    // Mettre à jour le graphique en temps réel
                    javafx.application.Platform.runLater(() -> SimulationParking.updateLineChart(this));
                    return;
                }
            }

            LOGGER.warning("❌ Pas de place disponible pour le véhicule " + vehicule.getRegistration());

        } catch (InterruptedException e) {
            LOGGER.warning("Erreur de synchronisation pendant le stationnement du véhicule.");

        } finally {
            if (syncStrategy == 2) placesLock.unlock();
        }
    }



    // Méthode pour libérer la place d'un véhicule
    public String getNom() {
        return nom;
    }
    public double reduirePrix(double prixActuel) {
        return prixActuel * 0.95; // Réduction de 5% par tour de négociation
    }
    public int getNbrPlacesOccupees() {
        int count = 0;
        for (boolean place : placesOccupe) {
            if (place) count++;
        }
        return count;
    }

    public int getNbrPlaces() {
        return nbrPlaces;
    }


}
