package sa4.gestion_parkings.model;

import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Logger;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import com.google.gson.Gson;
import javafx.scene.paint.Color;
import sa4.gestion_parkings.Main;

public class Parking {
    private static final Logger LOGGER = Logger.getLogger(Parking.class.getName());
    private static FileHandler fileHandler;
    private final Semaphore placesSemaphore;
    private final Lock placesLock = new ReentrantLock();
    private final List<ParkingSpace> parkingSpaces = new ArrayList<>();
    private final IStrategy strategy;
    private final int nbrPlaces;
    private final Main gui;
    private final int syncStrategy;

    // Ajout de la sauvegarde de l'état du parking
    private final File parkingStateFile = new File("parking_state.json");

    public Parking(int nbrPlaces, IStrategy strategy, Main app, int syncStrategy) {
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

        // Initialisation des places de parking
        for (int i = 0; i < nbrPlaces; i++) {
            parkingSpaces.add(new ParkingSpace(i));
        }

        this.strategy = strategy;
        this.nbrPlaces = nbrPlaces;
        this.gui = app;

        if (parkingStateFile.exists()) {
            chargerEtatParking();
        }
    }

    public void stationner(Vehicule vehicule) {
        long startAttemptTime = System.currentTimeMillis();
        LOGGER.info("Le véhicule " + vehicule.getRegistration() + " essaie de stationner.");

        try {
            if (syncStrategy == 1) {
                placesSemaphore.acquire();
            } else if (syncStrategy == 2) {
                placesLock.lock();
            }

            int place = strategy.trouverPlace(parkingSpaces, nbrPlaces);
            if (place == -1) {
                LOGGER.warning("Aucune place libre trouvée pour " + vehicule.getRegistration());
                return;
            }

            ParkingSpace parkingSpace = parkingSpaces.get(place);
            parkingSpace.occupy(vehicule);
            vehicule.setPlace(place);

            // Mise à jour de l'interface
            parkingSpace.updateGUI(gui);

            LOGGER.info("Le véhicule " + vehicule.getRegistration() + " est stationné en place " + place);
            sauvegarderEtatParking();
        } catch (Exception e) {
            LOGGER.severe("Erreur lors du stationnement du véhicule " + vehicule.getRegistration() + " : " + e.getMessage());
        } finally {
            if (syncStrategy == 2) {
                placesLock.unlock();
            }
        }

        long endAttemptTime = System.currentTimeMillis();
        long parkingWaitTime = endAttemptTime - startAttemptTime;
        LOGGER.info("Temps d'attente pour " + vehicule.getRegistration() + " : " + parkingWaitTime + " millisecondes.");
    }

    public void sortir(Vehicule vehicule) {
        LOGGER.info("Le véhicule " + vehicule.getRegistration() + " essaie de sortir.");

        if (vehicule.getPlace() < 0 || vehicule.getPlace() >= nbrPlaces) {
            LOGGER.warning("Le véhicule " + vehicule.getRegistration() + " tente de sortir d'une place invalide.");
            return;
        }

        try {
            if (syncStrategy == 2) {
                placesLock.lock();
            }

            // Simulation du temps de sortie
            Thread.sleep(parkingSpaces.get(vehicule.getPlace()).getOccupiedBy().getPlace());

            ParkingSpace parkingSpace = parkingSpaces.get(vehicule.getPlace());
            parkingSpace.vacate();  // Libérer la place

            // Mise à jour de l'interface
            parkingSpace.updateGUI(gui);

            LOGGER.info("Le véhicule " + vehicule.getRegistration() + " a quitté la place " + vehicule.getPlace());
            sauvegarderEtatParking();
        } catch (Exception e) {
            LOGGER.warning("Erreur lors de la sortie du véhicule " + vehicule.getRegistration() + " : " + e.getMessage());
        } finally {
            if (syncStrategy == 1) {
                placesSemaphore.release();
            } else if (syncStrategy == 2) {
                placesLock.unlock();
            }
        }
    }

    private void sauvegarderEtatParking() {
        try {
            Gson gson = new Gson();
            String json = gson.toJson(parkingSpaces);
            java.nio.file.Files.write(parkingStateFile.toPath(), json.getBytes());
        } catch (Exception e) {
            LOGGER.severe("Erreur lors de la sauvegarde de l'état du parking : " + e.getMessage());
        }
    }

    private void chargerEtatParking() {
        try {
            Gson gson = new Gson();
            String json = new String(java.nio.file.Files.readAllBytes(parkingStateFile.toPath()));
            ParkingSpace[] loadedSpaces = gson.fromJson(json, ParkingSpace[].class);
            for (int i = 0; i < loadedSpaces.length; i++) {
                parkingSpaces.set(i, loadedSpaces[i]);
            }
        } catch (Exception e) {
            LOGGER.warning("Erreur lors du chargement de l'état du parking : " + e.getMessage());
        }
    }
}
