package sa4.gestion_parkings;

public class Slot {
    private int id;
    private double x;
    private double y;
    private boolean isOccupied;
    private String parkingName;

    public Slot(int id, double x, double y, String parkingName) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.isOccupied = false;
        this.parkingName = parkingName;
    }

    // Getters et setters
    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isOccupied() { return isOccupied; }
    public void setOccupied(boolean occupied) { isOccupied = occupied; }
    public String getParkingName() { return parkingName; }
}
