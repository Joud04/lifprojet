package sa4.gestion_parkings.core.strategy;

import sa4.gestion_parkings.core.Slot;
import sa4.gestion_parkings.core.Vehicule;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Choisit la place libre la plus proche de l'entrée (distance de Manhattan
 * rangée + colonne). En cas d'égalité, la place au plus petit identifiant
 * est retenue pour rendre le choix déterministe.
 */
public class PlusProcheStrategy implements StrategieAllocation {

    @Override
    public Optional<Slot> choisirPlace(List<Slot> placesCandidates, Vehicule vehicule) {
        return placesCandidates.stream()
                .min(Comparator.comparingInt(Slot::distanceEntree)
                        .thenComparingInt(Slot::getId));
    }
}
