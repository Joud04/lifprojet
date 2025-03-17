package sa4.gestion_parkings;

import javafx.animation.TranslateTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.RotateTransition;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Car {
    private Image image;
    private ImageView imageView;
    private String immatriculation;
    private String type;
    private boolean abonne;
    private double prixPropose;
    private Stage detailStage;
    private double originalX;
    private double originalY;
    private double originalWidth;
    private double originalHeight;

    private Vehicule vehicule; // Référence à l'objet Vehicule
    // Constructeur modifié pour inclure les détails du véhicule
    public Car(double x, double y, String immatriculation, String type, boolean abonne, double prixPropose) {
        try {
            image = new Image("file:/home/jatallah/lifprojet/src/main/resources/data/car-removebg-preview.png", true); // true pour transparent
        } catch (Exception e) {
            System.err.println("Erreur : Impossible de charger l'image du véhicule.");
            e.printStackTrace();
            return;
        }

        this.immatriculation = immatriculation;
        this.type = type;
        this.abonne = abonne;
        this.prixPropose = prixPropose;
        this.originalX = x;
        this.originalY = y;
        this.originalWidth = 50;  // Exemple de largeur par défaut
        this.originalHeight = 70; // Exemple de hauteur par défaut


        imageView = new ImageView(image);
        imageView.setX(x);
        imageView.setY(y);
        imageView.setFitWidth(originalWidth);
        imageView.setFitHeight(originalHeight);

        // Ajouter un événement de survol de la souris pour afficher les détails
        imageView.setOnMouseEntered(event -> afficherDetails());

        // Ajouter un événement de sortie de la souris pour fermer la fenêtre immédiatement
        imageView.setOnMouseExited(event -> fermerDetails());

    }

    // Méthode pour afficher les détails dans une fenêtre personnalisée
    private void afficherDetails() {
        // Création d'une nouvelle fenêtre (Stage) pour afficher les détails
        if (detailStage == null || !detailStage.isShowing()) { // Vérifier si la fenêtre est fermée avant de la recréer
            detailStage = new Stage();
            detailStage.setTitle("Détails du véhicule");

            // Créer un VBox pour afficher le texte
            VBox vbox = new VBox();
            vbox.setSpacing(10);

            // Créer un Label pour afficher les informations du véhicule
            Label detailsLabel = new Label();
            String details = "Immatriculation : " + immatriculation + "\n" +
                    "Type : " + type + "\n" +
                    "Abonné : " + (abonne ? "Oui" : "Non") + "\n" +
                    "Prix proposé : " + prixPropose;
            detailsLabel.setText(details);

            vbox.getChildren().add(detailsLabel);

            // Créer la scène et l'ajouter au stage
            Scene scene = new Scene(vbox, 300, 150);
            detailStage.setScene(scene);

            // Positionner la fenêtre près de la voiture (en ajustant la position)
            detailStage.setX(imageView.getX() + imageView.getFitWidth());
            detailStage.setY(imageView.getY());

            // Afficher la fenêtre
            detailStage.show();
        }
    }

    // Méthode pour fermer la fenêtre quand la souris quitte le véhicule
    private void fermerDetails() {
        if (detailStage != null && detailStage.isShowing()) {
            detailStage.close();  // Fermer la fenêtre
            detailStage = null;   // Réinitialiser l'objet pour permettre la réouverture
        }
    }

    // Méthode pour simuler le mouvement de la voiture
    public void animateMovement(double toX, double toY) {
        TranslateTransition transition = new TranslateTransition(Duration.seconds(2), imageView); // Durée de l'animation
        transition.setToX(toX);
        transition.setToY(toY);
        transition.setCycleCount(1); // L'animation se joue une seule fois
        transition.setAutoReverse(true); // Permet à l'animation de revenir à son point de départ
        transition.play();
    }

    // Méthode pour un mouvement continu de la voiture
    public void animateContinuousMovement(double toX, double toY) {
        TranslateTransition transition = new TranslateTransition(Duration.seconds(2), imageView); // Durée de l'animation
        transition.setToX(toX);
        transition.setToY(toY);
        transition.setCycleCount(TranslateTransition.INDEFINITE); // L'animation boucle
        transition.setAutoReverse(true); // Permet à l'animation de revenir à son point de départ
        transition.play();
    }

    public ImageView getImageView() {
        return imageView;
    }

    public void updatePosition(double newX, double newY, double widthFactor, double heightFactor) {
        imageView.setX(newX);
        imageView.setY(newY);
        imageView.setFitWidth(originalWidth * widthFactor);
        imageView.setFitHeight(originalHeight * heightFactor);
    }
    public double getOriginalY() {
        return originalY;
    }
    public double getOriginalX() {
        return originalX;
    }
    public void setPosition(double x, double y) {
        imageView.setX(x);
        imageView.setY(y);
    }

    public void driveTo(double x, double y) {
        TranslateTransition transition = new TranslateTransition(Duration.seconds(3), imageView);
        transition.setToX(x - imageView.getX());
        transition.setToY(y - imageView.getY());
        transition.play();
    }

    public void driveThroughPath(double[][] path, boolean turnLeft) {
        SequentialTransition sequentialTransition = new SequentialTransition();

        for (int i = 0; i < path.length; i++) {
            TranslateTransition transition = new TranslateTransition(Duration.seconds(2), imageView);
            transition.setToX(path[i][0] - imageView.getX());
            transition.setToY(path[i][1] - imageView.getY());

            if (i == 0) {
                // Rotation pour entrer dans le parking (gauche ou droite)
                RotateTransition rotateTransition = new RotateTransition(Duration.seconds(1), imageView);
                rotateTransition.setByAngle(turnLeft ? -90 : 90); // Tourne à gauche (-90°) ou à droite (+90°)
                sequentialTransition.getChildren().add(rotateTransition);
            } else if (i == path.length - 1) {
                // Rotation finale pour se garer verticalement
                RotateTransition rotateToVertical = new RotateTransition(Duration.seconds(1), imageView);
                rotateToVertical.setByAngle(turnLeft ? 90 : -90); // Ajuster l'angle pour se garer verticalement
                sequentialTransition.getChildren().add(rotateToVertical);
            }

            sequentialTransition.getChildren().add(transition);
        }

        sequentialTransition.play();
    }
}
