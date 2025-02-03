package sa4.gestion_parkings.model;

import javafx.scene.paint.Color;

public class ParkingSpace {
    private final int id;  // Unique identifier for the parking space
    private boolean isOccupied;  // If the parking space is occupied
    private Vehicule occupiedBy;  // The vehicle currently occupying the space

    // Constructor
    public ParkingSpace(int id) {
        this.id = id;
        this.isOccupied = false;
        this.occupiedBy = null;
    }

    // Getters and setters
    public int getId() {
        return id;
    }

    public boolean isOccupied() {
        return isOccupied;
    }

    public Vehicule getOccupiedBy() {
        return occupiedBy;
    }

    public void occupy(Vehicule vehicule) {
        this.isOccupied = true;
        this.occupiedBy = vehicule;
    }

    public void vacate() {
        this.isOccupied = false;
        this.occupiedBy = null;
    }

    // Method to simulate changing the visual representation of the parking space
    public void updateGUI(Main gui) {
        int numColumns = (int) Math.ceil(Math.sqrt(Parking.MAX_SPOTS)); // Adjust according to the number of total spots
        int col = id % numColumns;
        int row = id / numColumns;

        if (isOccupied) {
            gui.setRectangleColor(col, row, Color.RED);  // Occupied space (red)
            gui.setRectangleText(col, row, occupiedBy.getRegistration());
        } else {
            gui.setRectangleColor(col, row, Color.GREEN); // Free space (green)
            gui.setRectangleText(col, row, "");
        }
    }
}
