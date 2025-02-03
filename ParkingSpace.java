package sa4.gestion_parkings.model;

public class ParkingSpace {
    private final int zone;
    private final String spaceID;
    private boolean available;
    private Vehicle vehicle;

    public ParkingSpace(int zone, String spaceID) {
        this.zone = zone;
        this.spaceID = spaceID;
        this.available = true;
        this.vehicle = null;
    }

    public int getZone() {
        return zone;
    }

    public String getSpaceID() {
        return spaceID;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailability(boolean available) {
        this.available = available;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
        this.available = (vehicle == null);
    }

    public void occupy(Vehicle vehicle) {
        setVehicle(vehicle);
    }

    public void vacate() {
        setVehicle(null);
    }

    @Override
    public String toString() {
        return "ParkingSpace{" +
                "zone=" + zone +
                ", spaceID='" + spaceID + '\'' +
                ", available=" + available +
                ", vehicle=" + (vehicle != null ? vehicle.getLicensePlate() : "None") +
                '}';
    }
}
