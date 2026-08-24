package sa4.gestion_parkings.core;

/**
 * Types de places disponibles dans un parking.
 * Chaque type impose des règles de compatibilité avec les véhicules.
 */
public enum TypePlace {
    STANDARD("Standard"),
    VIP("VIP"),
    HANDICAPE("Handicapé"),
    ELECTRIQUE("Électrique");

    private final String libelle;

    TypePlace(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
