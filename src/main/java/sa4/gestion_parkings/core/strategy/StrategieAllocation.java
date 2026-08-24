package sa4.gestion_parkings.core.strategy;

import sa4.gestion_parkings.core.Slot;
import sa4.gestion_parkings.core.Vehicule;

import java.util.List;
import java.util.Optional;

/**
 * Stratégie de choix d'une place parmi les places libres et compatibles
 * avec le véhicule. Remplace l'ancienne interface IStrategy.
 */
public interface StrategieAllocation {

    /**
     * Choisit une place parmi les candidates.
     *
     * @param placesCandidates places libres, déjà filtrées sur la compatibilité de type
     * @param vehicule         véhicule à garer
     * @return la place choisie, ou vide si aucune ne convient
     */
    Optional<Slot> choisirPlace(List<Slot> placesCandidates, Vehicule vehicule);
}
