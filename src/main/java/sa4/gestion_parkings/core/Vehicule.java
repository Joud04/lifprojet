package sa4.gestion_parkings.core;

import java.util.Objects;

/**
 * Véhicule cherchant à se garer. Objet de données immuable :
 * la logique de stationnement est portée par {@link Parking}
 * et la négociation par le paquet negotiation.
 */
public final class Vehicule {

    private final String immatriculation;
    private final boolean abonne;
    private final double prixPropose;
    private final TypePlace besoinPlace;

    public Vehicule(String immatriculation, boolean abonne, double prixPropose) {
        this(immatriculation, abonne, prixPropose, TypePlace.STANDARD);
    }

    public Vehicule(String immatriculation, boolean abonne, double prixPropose, TypePlace besoinPlace) {
        if (immatriculation == null || immatriculation.isBlank()) {
            throw new IllegalArgumentException("L'immatriculation ne peut pas être vide");
        }
        if (prixPropose < 0) {
            throw new IllegalArgumentException("Le prix proposé ne peut pas être négatif : " + prixPropose);
        }
        this.immatriculation = immatriculation.trim().toUpperCase();
        this.abonne = abonne;
        this.prixPropose = prixPropose;
        this.besoinPlace = besoinPlace == null ? TypePlace.STANDARD : besoinPlace;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public boolean isAbonne() {
        return abonne;
    }

    public double getPrixPropose() {
        return prixPropose;
    }

    public TypePlace getBesoinPlace() {
        return besoinPlace;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicule autre)) return false;
        return immatriculation.equals(autre.immatriculation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(immatriculation);
    }

    @Override
    public String toString() {
        return "Vehicule{" + immatriculation + ", abonne=" + abonne
                + ", prixPropose=" + prixPropose + ", besoin=" + besoinPlace + '}';
    }
}
