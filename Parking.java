package sa4.gestion_parkings.model;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import com.google.gson.Gson;
import sa4.gestion_parkings.utils.GSONHandler;

public class Parking {
    private final Semaphore placesSemaphore;
    private final Lock placesLock = new ReentrantLock();
    private final List<ParkingSpace> parkingSpaces = new ArrayList<>();
    private final int nbrPlaces;
    
    private static final String PARKING_STATE_FILE = "parking_state.json";

    public Parking(int nbrPlaces) {
        this.placesSemaphore = new Semaphore(nbrPlaces, true);
        this.nbrPlaces = nbrPlaces;

        for (int i = 0; i < nbrPlaces; i++) {
            parkingSpaces.add(new ParkingSpace(i / 10 + 1, String.format("P%03d", i)));
        }

        loadParkingState();
    }

    public synchronized boolean parkVehicle(Vehicle vehicle) {
        try {
            placesSemaphore.acquire();
            placesLock.lock();
            
            for (ParkingSpace space : parkingSpaces) {
                if (space.isAvailable()) {
                    space.occupy(vehicle);
                    saveParkingState();
                    return true;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            placesLock.unlock();
        }
        return false;
    }

    public synchronized boolean removeVehicle(Vehicle vehicle) {
        placesLock.lock();
        try {
            for (ParkingSpace space : parkingSpaces) {
                if (space.getVehicle() != null && space.getVehicle().equals(vehicle)) {
                    space.vacate();
                    placesSemaphore.release();
                    saveParkingState();
                    return true;
                }
            }
        } finally {
            placesLock.unlock();
        }
        return false;
    }

    private void saveParkingState() {
        GSONHandler.save(PARKING_STATE_FILE, parkingSpaces);
    }

    private void loadParkingState() {
        List<ParkingSpace> loadedSpaces = GSONHandler.loadParkingSpaces(PARKING_STATE_FILE);
        if (loadedSpaces != null && !loadedSpaces.isEmpty()) {
            parkingSpaces.clear();
            parkingSpaces.addAll(loadedSpaces);
        }
    }

    public List<ParkingSpace> getParkingSpaces() {
        return parkingSpaces;
    }
}
