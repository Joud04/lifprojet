package sa4.gestion_parkings;

import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class Vehicule {
    private String registration;
    private String type; // voiture uniquement
    private boolean isAbonne;
    private double prixPropose;
    private Circle representation;
    private double positionX;
    private double positionY;

    public Vehicule(String registration, String type, boolean isAbonne, double prixPropose) {
        if (!estTypeValide(type)) {
            throw new IllegalArgumentException("Type de véhicule invalide : " + type);
        }
        this.registration = registration;
        this.type = "voiture"; // Forcer le type à voiture
        this.isAbonne = isAbonne;
        this.prixPropose = prixPropose;
        this.positionX = 50; // Position initiale
        this.positionY = 50;
        this.representation = creerRepresentationGraphique();
    }

    public String getRegistration() {
        return registration;
    }

    public String getType() {
        return type;
    }

    public boolean isAbonne() {
        return isAbonne;
    }

    public double getPrixPropose() {
        return prixPropose;
    }

    public Circle getRepresentation() {
        return representation;
    }

    public double getPositionX() {
        return positionX;
    }

    public double getPositionY() {
        return positionY;
    }

    public void setPosition(double x, double y) {
        this.positionX = x;
        this.positionY = y;
        this.representation.setCenterX(x);
        this.representation.setCenterY(y);
    }

    private Circle creerRepresentationGraphique() {
        Circle circle = new Circle(10); // Rayon de 10 pixels
        circle.setFill(Color.BLUE); // Couleur des voitures
        circle.setStroke(Color.BLACK);
        return circle;
    }

    public void deplacerVers(double destinationX, double destinationY, double vitesse) {
        Thread thread = new Thread(() -> {
            while (Math.abs(positionX - destinationX) > 1 || Math.abs(positionY - destinationY) > 1) {
                double deltaX = destinationX - positionX;
                double deltaY = destinationY - positionY;
                double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY);
                double stepX = (deltaX / distance) * vitesse;
                double stepY = (deltaY / distance) * vitesse;

                positionX += stepX;
                positionY += stepY;

                representation.setCenterX(positionX);
                representation.setCenterY(positionY);

                try {
                    Thread.sleep(30);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        thread.start();
    }

    public static boolean estTypeValide(String type) {
        return type.equalsIgnoreCase("voiture");
    }
}
