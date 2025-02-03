package sa4.gestion_parkings;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class VehiculeLoader {
    private static final String FILE_PATH = "/home/aazerkane/lifprojet/src/main/resources/data/vehicules.txt";

    public static List<Vehicule> chargerVehicules() throws IOException {
        List<Vehicule> vehicules = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(FILE_PATH))) {
            String line;
            while ((line = br.readLine()) != null) {
                Vehicule vehicule = creerVehiculeDepuisLigne(line);
                if (vehicule != null) {
                    vehicules.add(vehicule);
                }
            }
        }
        return vehicules;
    }

    private static Vehicule creerVehiculeDepuisLigne(String line) {
        String[] parts = line.split(",");
        if (parts.length != 4) {
            System.err.println("Ligne invalide (nombre d'éléments incorrect) : " + line);
            return null;
        }
        try {
            String registration = parts[0].trim();
            String type = parts[1].trim().toLowerCase();

            // Valider uniquement les voitures
            if (!type.equals("voiture")) {
                System.err.println("Type de véhicule non pris en charge : " + type);
                return null;
            }

            boolean isAbonne = Boolean.parseBoolean(parts[2].trim());
            double prixPropose = Double.parseDouble(parts[3].trim());
            return new Vehicule(registration, type, isAbonne, prixPropose);
        } catch (Exception e) {
            System.err.println("Erreur lors du traitement de la ligne : " + line);
            e.printStackTrace();
            return null;
        }
    }
}
