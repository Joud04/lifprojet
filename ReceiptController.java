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
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import sa4.gestion_parkings.model.ParkingReceipt;
import sa4.gestion_parkings.model.ParkingSpace;
import sa4.gestion_parkings.model.Vehicle;
import sa4.gestion_parkings.utils.GSONHandler;

public class ReceiptController {
    private ApplicationController main;
    private ObservableList<ParkingReceipt> receipts = FXCollections.observableArrayList();
    private int receiptCount = 0;
    
    @FXML private TextField receiptNumberTextField;
    @FXML private TextArea receiptTextArea;
    @FXML private Label receiptMessageLabel;
    
    public void init(ApplicationController applicationController) {
        this.main = applicationController;
    }
    
    public String generateReceiptNumber() {
        return "R" + receiptCount++;
    }
    
    public void addReceipt(String receiptNumber, ParkingSpace space, long timeEntered, Vehicle vehicle) {
        ParkingReceipt receipt = new ParkingReceipt(receiptNumber, space, timeEntered, vehicle);
        receipts.add(receipt);
    }
    
    public void printReceiptList() {
        receipts.forEach(System.out::println);
    }
    
    public void save() {
        GSONHandler.save("parking_receipts.json", receipts);
    }
    
    public void load() {
        receipts = FXCollections.observableArrayList(GSONHandler.loadParkingReceipts("parking_receipts.json"));
        if (!receipts.isEmpty()) {
            String lastReceiptNumber = receipts.get(receipts.size() - 1).getReceiptNumber();
            receiptCount = Integer.parseInt(lastReceiptNumber.substring(1));
        }
    }
}
