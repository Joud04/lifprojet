package sa4.gestion_parkings;

import java.util.HashMap;

public class Parking {
    String id;
    private HashMap<String, Double> tarifs; // type -> tarif/h
    private int nbPlaces;
    private boolean isLibre;

    public Parking(String id, HashMap<String, Double> tarifs, int nbPlaces) {
        this.id = id;
        this.tarifs = tarifs;
        this.nbPlaces = nbPlaces;
        this.isLibre = true;
    }

    public boolean accepterVehicule(Vehicule vehicule, String date, int heure) {
        if (nbPlaces <= 0 || !isLibre) return false;

        double tarifBase = tarifs.getOrDefault(vehicule.getType(), Double.MAX_VALUE);
        if (isWeekend(date)) {
            tarifBase += 5;
        }
        if (isNight(heure)) {
            tarifBase += 2;
        }

        double tarifFinal = vehicule.isAbonne() ? tarifBase * 0.6 : tarifBase;
        if (vehicule.getPrixPropose() >= tarifFinal) {
            nbPlaces--;
            return true;
        }
        return false;
    }

    public int getNbPlaces() {
        return nbPlaces;
    }

    public boolean isLibre() {
        return isLibre;
    }

    private boolean isWeekend(String date) {
        return date.equals("Samedi") || date.equals("Dimanche");
    }

    private boolean isNight(int heure) {
        return heure >= 20 || heure < 5;
    }
}
