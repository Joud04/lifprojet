package sa4.gestion_parkings.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Charge les véhicules depuis un fichier CSV embarqué dans les ressources.
 * Format : {@code immatriculation,type,abonne,prixPropose[,besoinPlace]}.
 * Les lignes mal formées sont ignorées avec un avertissement, jamais bloquantes.
 */
public final class ChargeurVehicules {

    private static final Logger LOGGER = Logger.getLogger(ChargeurVehicules.class.getName());

    private ChargeurVehicules() {
    }

    /** Charge depuis une ressource du classpath (ex. {@code /data/vehicules.txt}). */
    public static List<Vehicule> depuisRessource(String cheminRessource) {
        InputStream flux = ChargeurVehicules.class.getResourceAsStream(cheminRessource);
        if (flux == null) {
            LOGGER.severe("Ressource introuvable : " + cheminRessource);
            return List.of();
        }
        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8))) {
            return lire(lecteur);
        } catch (IOException e) {
            LOGGER.severe("Erreur de lecture de " + cheminRessource + " : " + e.getMessage());
            return List.of();
        }
    }

    static List<Vehicule> lire(BufferedReader lecteur) throws IOException {
        List<Vehicule> vehicules = new ArrayList<>();
        String ligne;
        while ((ligne = lecteur.readLine()) != null) {
            if (ligne.isBlank()) {
                continue;
            }
            try {
                vehicules.add(analyserLigne(ligne));
            } catch (RuntimeException e) {
                LOGGER.warning("Ligne mal formée ignorée : \"" + ligne + "\" (" + e.getMessage() + ")");
            }
        }
        return vehicules;
    }

    static Vehicule analyserLigne(String ligne) {
        String[] champs = ligne.split(",");
        if (champs.length < 4) {
            throw new IllegalArgumentException("4 champs minimum attendus");
        }
        String immatriculation = champs[0];
        boolean abonne = Boolean.parseBoolean(champs[2].trim());
        double prixPropose = Double.parseDouble(champs[3].trim());
        TypePlace besoin = champs.length >= 5
                ? TypePlace.valueOf(champs[4].trim().toUpperCase())
                : TypePlace.STANDARD;
        return new Vehicule(immatriculation, abonne, prixPropose, besoin);
    }
}
