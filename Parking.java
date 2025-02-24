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

    public Parking(String nom, int nbrPlaces, int x, int y, IStrategy strategy, Main giu, int syncStrategy) {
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

        // Initialisation des places de parking
        for (int i = 0; i < nbrPlaces; i++) {
            tempPlace.add((i % 5 + 1) * 1000L);
            placesOccupe.add(false);
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    // Méthode pour vérifier s'il y a des places disponibles
    public boolean isPlaceDisponible() {
        boolean available = false;
        for (boolean place : placesOccupe) {
            if (!place) { // Si une place est libre
                available = true;
                break;
            }
        }
        LOGGER.info("État des places : " + placesOccupe.toString() + " -> " + (available ? "Place disponible" : "Aucune place disponible"));
        return available;
    }

    // Méthode pour stationner un véhicule
    public void stationner(Vehicule vehicule) {
        LOGGER.info("Le véhicule " + vehicule.getRegistration() + " essaie de stationner.");

        try {
            if (syncStrategy == 1) placesSemaphore.acquire();
            else if (syncStrategy == 2) placesLock.lock();

            int place = strategy.trouverPlace(tempPlace, placesOccupe, nbrPlaces);
            if (place == -1) {
                LOGGER.warning("❌ Pas de place disponible pour le véhicule " + vehicule.getRegistration());
            } else {
                LOGGER.info("🚗 Le véhicule " + vehicule.getRegistration() + " se gare à la place " + place);
                placesOccupe.set(place, true);
                // Suppression des appels aux méthodes setRectangleColor et setRectangleText
            }
        } catch (InterruptedException e) {
            LOGGER.warning("Erreur de synchronisation pendant le stationnement du véhicule.");
        } finally {
            if (syncStrategy == 1) placesSemaphore.release();
            else if (syncStrategy == 2) placesLock.unlock();
        }
    }

    // Méthode pour libérer la place d'un véhicule
    public void sortir(Vehicule vehicule) {
        vehicule.setPlace(-1);  // Exemple de libération de la place
        LOGGER.info("Le véhicule " + vehicule.getRegistration() + " est sorti du parking.");
    }
    public String getNom() {
        return nom;
    }
    public double reduirePrix(double prixActuel) {
        return prixActuel * 0.95; // Réduction de 5% par tour de négociation
    }

}
