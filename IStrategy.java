package sa4.gestion_parkings;

import java.util.List;

public interface IStrategy {
    public int trouverPlace(List<Long> tempPlace, List<Boolean> placeOccupe, int nbrPlaces);
}