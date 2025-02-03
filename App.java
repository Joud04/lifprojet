package sa4.gestion_parkings;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage primaryStage) {
        // Configure JavaFX UI here
        ParkingSystemUI ui = new ParkingSystemUI();
        Scene scene = new Scene(ui.getRoot(), 800, 600);
        primaryStage.setTitle("Gestion Intelligente des Parkings");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
