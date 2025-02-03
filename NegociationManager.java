package sa4.gestion_parkings;

import java.util.List;

public class NegociationManager {
    private List<Parking> parkings;

    public NegociationManager(List<Parking> parkings) {
        this.parkings = parkings;
    }

    public boolean gererVehicule(Vehicule vehicule, String date, int heure) {
        for (Parking parking : parkings) {
            if (parking.accepterVehicule(vehicule, date, heure)) {
                System.out.println("Vehicule " + vehicule.getRegistration() + " a été accepté par le parking " + parking.id);
                return true;
            }
        }
        System.out.println("Vehicule " + vehicule.getRegistration() + " n'a été accepté par aucun parking.");
        return false;
    }
}
