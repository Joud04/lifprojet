package sa4.gestion_parkings.core;

import java.util.Optional;

/**
 * Résultat d'une tentative d'entrée dans un parking : soit un ticket,
 * soit un motif de refus explicite.
 */
public record ResultatEntree(Statut statut, Optional<Ticket> ticket) {

    public enum Statut {
        ACCEPTE,
        PARKING_PLEIN,
        NEGOCIATION_ECHOUEE,
        DEJA_STATIONNE
    }

    public static ResultatEntree accepte(Ticket ticket) {
        return new ResultatEntree(Statut.ACCEPTE, Optional.of(ticket));
    }

    public static ResultatEntree refuse(Statut statut) {
        if (statut == Statut.ACCEPTE) {
            throw new IllegalArgumentException("Un refus ne peut pas porter le statut ACCEPTE");
        }
        return new ResultatEntree(statut, Optional.empty());
    }

    public boolean estAccepte() {
        return statut == Statut.ACCEPTE;
    }
}
