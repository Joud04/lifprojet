package sa4.gestion_parkings;
import javafx.animation.TranslateTransition;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;

public class Car {
    private Image image;
    private ImageView imageView;
    private String immatriculation;
    private String type;
    private boolean abonne;
    private double prixPropose;
    private Alert alert;

    // Constructeur modifié pour inclure les détails du véhicule
    public Car(double x, double y, String immatriculation, String type, boolean abonne, double prixPropose) {
        try {
            image = new Image("file:/home/aazerkane/lifprojet_sa4/src/main/resources/data/car.png", true); // true pour transparent
        } catch (Exception e) {
            System.err.println("Erreur : Impossible de charger l'image du véhicule.");
            e.printStackTrace();
            return;
        }

        this.immatriculation = immatriculation;
        this.type = type;
        this.abonne = abonne;
        this.prixPropose = prixPropose;

        imageView = new ImageView(image);
        imageView.setFitWidth(30);
        imageView.setFitHeight(50);
        imageView.setX(x);
        imageView.setY(y);

        // Ajouter un événement de survol de la souris pour afficher les détails
        imageView.setOnMouseEntered(event -> afficherDetails());

        // Ajouter un événement de sortie de la souris pour fermer la fenêtre immédiatement
        imageView.setOnMouseExited(event -> fermerDetails());
    }

    // Méthode pour afficher les détails dans une fenêtre pop-up
    private void afficherDetails() {
        alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Détails du véhicule");
        alert.setHeaderText("Informations sur le véhicule : " + immatriculation);

        String details = "Immatriculation : " + immatriculation + "\n" +
                "Type : " + type + "\n" +
                "Abonné : " + (abonne ? "Oui" : "Non") + "\n" +
                "Prix proposé : " + prixPropose;

        alert.setContentText(details);
        alert.show();
    }

    // Méthode pour fermer l'alerte quand la souris quitte le véhicule
    private void fermerDetails() {
        if (alert != null) {
            alert.close();  // Fermer l'alerte immédiatement
        }
    }

    public ImageView getImageView() {
        return imageView;
    }

    public void driveTo(double x, double y) {
        TranslateTransition transition = new TranslateTransition(Duration.seconds(3), imageView);
        transition.setToX(x - imageView.getX());
        transition.setToY(y - imageView.getY());
        transition.play();
    }
}
