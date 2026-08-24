package sa4.gestion_parkings.core;

/**
 * Place de parking identifiée par sa position (rangée, colonne).
 * L'accès concurrent est protégé par le verrou du {@link Parking} propriétaire :
 * cette classe ne doit jamais être mutée en dehors de ce verrou.
 */
public class Slot {

    private final int id;
    private final int rangee;
    private final int colonne;
    private final TypePlace type;
    private String immatriculationOccupant; // null si libre

    public Slot(int id, int rangee, int colonne, TypePlace type) {
        this.id = id;
        this.rangee = rangee;
        this.colonne = colonne;
        this.type = type == null ? TypePlace.STANDARD : type;
    }

    public int getId() {
        return id;
    }

    public int getRangee() {
        return rangee;
    }

    public int getColonne() {
        return colonne;
    }

    public TypePlace getType() {
        return type;
    }

    public boolean isOccupied() {
        return immatriculationOccupant != null;
    }

    public String getImmatriculationOccupant() {
        return immatriculationOccupant;
    }

    void occuper(String immatriculation) {
        this.immatriculationOccupant = immatriculation;
    }

    void liberer() {
        this.immatriculationOccupant = null;
    }

    /**
     * Distance (en nombre de places) jusqu'à l'entrée du parking,
     * supposée en rangée 0, colonne 0. Utilisée par la stratégie "place la plus proche".
     */
    public int distanceEntree() {
        return rangee + colonne;
    }

    @Override
    public String toString() {
        return "Slot{" + id + ", r" + rangee + "c" + colonne + ", " + type
                + (isOccupied() ? ", occupé par " + immatriculationOccupant : ", libre") + '}';
    }
}
