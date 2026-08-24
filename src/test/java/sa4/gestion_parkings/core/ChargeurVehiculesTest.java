package sa4.gestion_parkings.core;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du chargement des véhicules depuis le fichier CSV.
 */
class ChargeurVehiculesTest {

    private static List<Vehicule> lire(String contenu) throws IOException {
        return ChargeurVehicules.lire(new BufferedReader(new StringReader(contenu)));
    }

    @Test
    void chargeUneLigneValide() throws IOException {
        List<Vehicule> vehicules = lire("QR034WX,voiture,false,4.0\n");

        assertEquals(1, vehicules.size());
        Vehicule vehicule = vehicules.get(0);
        assertEquals("QR034WX", vehicule.getImmatriculation());
        assertFalse(vehicule.isAbonne());
        assertEquals(4.0, vehicule.getPrixPropose(), 1e-9);
        assertEquals(TypePlace.STANDARD, vehicule.getBesoinPlace());
    }

    @Test
    void chargeLeTypeDePlaceOptionnel() throws IOException {
        List<Vehicule> vehicules = lire("ST789YZ,voiture,true,6.0,electrique\n");

        assertEquals(TypePlace.ELECTRIQUE, vehicules.get(0).getBesoinPlace());
        assertTrue(vehicules.get(0).isAbonne());
    }

    @Test
    void ignoreLesLignesMalFormeesSansBloquer() throws IOException {
        String contenu = String.join("\n",
                "QR034WX,voiture,false,4.0",
                "ligne,invalide",
                "AB123CD,voiture,true,pasunnombre",
                "",
                "ST789YZ,voiture,true,6.0");

        List<Vehicule> vehicules = lire(contenu);

        assertEquals(2, vehicules.size());
        assertEquals("QR034WX", vehicules.get(0).getImmatriculation());
        assertEquals("ST789YZ", vehicules.get(1).getImmatriculation());
    }

    @Test
    void leFichierEmbarqueSeChargeSansErreur() {
        List<Vehicule> vehicules = ChargeurVehicules.depuisRessource("/data/vehicules.txt");
        assertFalse(vehicules.isEmpty(), "Le fichier embarqué doit contenir des véhicules");
    }

    @Test
    void uneRessourceIntrouvableRenvoieUneListeVide() {
        assertTrue(ChargeurVehicules.depuisRessource("/data/inexistant.txt").isEmpty());
    }
}
