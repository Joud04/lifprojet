package sa4.gestion_parkings;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class TestNegociation {
    private static final Logger LOGGER = Logger.getLogger(TestNegociation.class.getName());

    public static void main(String[] args) {
        // Création de l'instance principale (nécessaire pour Parking)
        Main mainInstance = new Main();
        int autreValeur = 10; // Valeur requise par le constructeur Parking (ajuste si besoin)

        // Création des parkings avec leurs stratégies respectives
        Parking p1 = new Parking("P1", 144, 10, 20, new StrategiePremierLibre(), mainInstance, 1);
        Parking p2 = new Parking("P2", 144, 30, 40, new StrategiePremierLibre(), mainInstance, 1);
        LOGGER.info("✅ Parkings créés avec succès : " + p1.getNom() + " et " + p2.getNom());



        // Chargement des véhicules depuis le fichier
        List<Vehicule> vehicules = chargerVehicules("/home/aazerkane/lifprojet_sa4/src/main/resources/data/vehicules.txt");
        LOGGER.info("🚗 Nombre total de véhicules chargés : " + vehicules.size());
        // Processus de négociation
        for (Vehicule vehicule : vehicules) {
            LOGGER.info("🔍 Tentative de stationnement pour " + vehicule.getRegistration() + " (Prix proposé: " + vehicule.getPrixPropose() + "€, Abonné: " + (vehicule.isAbonne() ? "Oui" : "Non") + ")");
            boolean accepte = NegociationManager.negocier(vehicule, p1, p2);

        }
    }

    private static List<Vehicule> chargerVehicules(String fichier) {
        List<Vehicule> vehicules = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(fichier))) {
            String ligne;
            while ((ligne = br.readLine()) != null) {
                String[] data = ligne.split(",");
                if (data.length == 4) {
                    String immatriculation = data[0];
                    boolean abonne = Boolean.parseBoolean(data[2]);
                    double prixPropose = Double.parseDouble(data[3]);

                    Vehicule vehicule = new Vehicule(immatriculation, abonne, prixPropose, null);
                    vehicules.add(vehicule);

                    LOGGER.info("📄 Chargement du véhicule : " + immatriculation + " (Prix proposé: " + prixPropose + "€, Abonné: " + (abonne ? "Oui" : "Non") + ")");
                }
            }
        } catch (IOException e) {
            LOGGER.severe("❌ Erreur lors du chargement du fichier : " + e.getMessage());
        }
        return vehicules;
    }
}
