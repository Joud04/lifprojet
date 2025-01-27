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

public class Parking {
    private static final Logger LOGGER = Logger.getLogger(Parking.class.getName());
    private final Semaphore placesSemaphore;
    private final Lock placesLock = new ReentrantLock();
    private final List<Long> tempPlace = new ArrayList<>();
    private final List<Boolean> placesOccupe = new ArrayList<>();
    private final IStrategy strategy;
    private final int nbrPlaces;
    private final App gui;
    private final int syncStrategy;

    public Parking(int nbrPlaces, IStrategy strategy, App app, int syncStrategy) {
        // Configuration du fichier de journalisation
        try {
            FileHandler fileHandler = new FileHandler("../app.log", false);
            fileHandler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fileHandler);
            LOGGER.info("Fichier de journalisation configuré avec succès");
        } catch (Exception e) {
            LOGGER.severe("Échec de la configuration du fichier de journalisation : " + e.getMessage());
            System.exit(1);
        }
        // Initialisation des sémaphores et des mutex pour les stratégies de gestion
        this.placesSemaphore = new Semaphore(nbrPlaces, true);
        this.syncStrategy = syncStrategy;
        // Liste contenant le temps nécessaire pour sortir de chaque place, et liste des places occupées
        for (int i = 0; i < nbrPlaces; i++) {
            tempPlace.add((i % 5 + 1) * 1000L); //Valeurs: 1000, 2000, 3000, 4000, 5000
            placesOccupe.add(false);
        }
        this.strategy = strategy;
        this.nbrPlaces = nbrPlaces;
        this.gui = app;
    }

    public void stationner(Vehicule vehicule) throws Exception {
        long startAttemptTime = System.currentTimeMillis();
        LOGGER.info("La voiture " + vehicule.getRegistration());

        if (syncStrategy == 1) {
            placesSemaphore.acquire();
        } else if (syncStrategy == 2) {
            placesLock.lock();
        }

        try {
            int place = strategy.trouverPlace(tempPlace, placesOccupe, nbrPlaces);
            if (place == -1) {
                throw new Exception("Aucune place libre trouvée.");
            }
            placesOccupe.set(place, true); // Place occupée
            int numColumns = (int) Math.ceil(Math.sqrt(nbrPlaces));
            int col = place % numColumns;
            int row = place / numColumns;
            gui.setRectangleColor(col, row, Color.RED); // Couleur rouge pour dire que la place est occupée
            gui.setRectangleText(col, row, vehicule.getRegistration()); // Mettre l'immatriculation dans l'interface
            vehicule.setPlace(place);
            LOGGER.info("Le vehicule " + vehicule.getRegistration() + " a stationné !");
        } finally {
            if (syncStrategy == 2) {
                placesLock.unlock();
            }
        }
        long endAttemptTime = System.currentTimeMillis();
        long parkingWaitTime = endAttemptTime - startAttemptTime;
        LOGGER.info("Temps d'attente pour le vehicule " + vehicule.getRegistration() + " : " + parkingWaitTime + "millisecondes");
    }

    public void sortir(Vehicule vehicule) {
        LOGGER.info("Le vehicule " + vehicule.getRegistration() + " essaie de sortir");

        if (syncStrategy == 2) {
            placesLock.lock();
        }

        try {
            Thread.sleep(tempPlace.get(vehicule.getPlace())); // Temps nécessaire pour sortir de la place
            placesOccupe.set(vehicule.getPlace(), false); // Marquer la place comme libre
            int numColumns = (int) Math.ceil(Math.sqrt(nbrPlaces));
            int col = vehicule.getPlace() % numColumns;
            int row = vehicule.getPlace() / numColumns;
            gui.setRectangleColor(col, row, Color.GREEN); // Couleur verte pour dire que la place est libre
            gui.setRectangleText(col, row, ""); // Enlever le texte de l'immatriculation
            LOGGER.info("Le vehicule " + vehicule.getRegistration() + " a sorti !");
        } catch (Exception e) {
            LOGGER.warning("Exception : " + e.getMessage());
        } finally {
            if (syncStrategy == 1) {
                placesSemaphore.release();
            } else if (syncStrategy == 2) {
                placesLock.unlock();
            }
        }
    }
}
