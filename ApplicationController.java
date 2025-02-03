package sa4.gestion_parkings.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import sa4.gestion_parkings.model.ParkingSpace;
import sa4.gestion_parkings.model.Vehicle;
import sa4.gestion_parkings.utils.GSONHandler;

public class ApplicationController {
    @FXML private RegisterVehicleController registerVehicleController;
    @FXML private CarParkController carparkController;
    @FXML private ReceiptController receiptController;

    public void loadAdminTabs() {
        System.out.println("Loading admin tabs...");
    }

    public void loadCustomerTabs() {
        System.out.println("Loading customer tabs...");
    }

    @FXML public void loadLoginPage(ActionEvent event) throws IOException {
        saveData();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/uk/ac/aber/dcs/mcp/GUI/view/LoginView.fxml"));
        Parent mainApplicationParent = loader.load();
        Scene mainApplicationScene = new Scene(mainApplicationParent);
        Stage window = (Stage) ((Node) event.getSource()).getScene().getWindow();
        window.setScene(mainApplicationScene);
    }

    @FXML private void initialize() {
        registerVehicleController.init(this);
        carparkController.init(this);
        receiptController.init(this);
    }

    @FXML public void exitApplication() {
        saveData();
        Platform.exit();
    }

    @FXML public void printStatusInConsole() {
        System.out.println("\nCarpark Status");
        carparkController.printCarpark();
        System.out.println("\nReceipt List");
        receiptController.printReceiptList();
    }

    public void setVehicleToSpace(Vehicle vehicle) {
        ParkingSpace space = carparkController.setVehicleToSpace(vehicle);
        if (space != null) {
            long timeEntered = System.currentTimeMillis();
            String receiptNumber = receiptController.generateReceiptNumber();
            receiptController.addReceipt(receiptNumber, space, timeEntered, vehicle);
        } else {
            registerVehicleController.outputCarparkFullMessage();
        }
    }

    public void saveData() {
        System.out.println("Saving data...");
        receiptController.save();
        carparkController.save();
    }

    public void loadData() {
        System.out.println("Loading data...");
        receiptController.load();
        carparkController.load();
    }
}
