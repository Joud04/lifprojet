package sa4.gestion_parkings.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import java.util.Calendar;
import com.google.gson.Gson;

/**
 * Le contrôleur pour gérer les reçus de parking
 */
public class ReceiptController {

    // Référence au contrôleur principal, ApplicationController
    private ApplicationController main;

    private ObservableList<ParkingReceipt> receipts = FXCollections.observableArrayList();
    private ParkingReceipt currentReceiptObject;
    private double totalAmount = 0;
    private double amountPaid = 0;
    private int receiptCount = 0;
    private double[] zoneRates;

    @FXML private TextField receiptNumberTextField;
    @FXML private TextArea receiptTextArea;
    @FXML private VBox paymentSection;
    @FXML private Label receiptMessageLabel;
    @FXML private Label totalAmountLabel;
    @FXML private Label amountPaidLabel;
    @FXML private Label changeMessageLabel;
    @FXML private TextField amountTextField;
    @FXML private Button exitCarparkButton;
    @FXML private Button paymentButton;

    /**
     * Initialisation du contrôleur principal
     * @param applicationController Le contrôleur principal
     */
    public void init(ApplicationController applicationController) {
        this.main = applicationController;
    }

    /**
     * Réinitialise l'onglet au démarrage
     */
    public void resetTabToDefault() {
        currentReceiptObject = null;
        receiptMessageLabel.setText("");
        receiptNumberTextField.setText("");
        receiptTextArea.setText("");
        changeMessageLabel.setText("");
        paymentSection.setDisable(true);
        totalAmountLabel.setText(String.format("Total amount: 0.00 unit(s)"));
        amountPaidLabel.setText("Amount paid: 0.00 unit(s)");
        paymentButton.setDisable(true);
        exitCarparkButton.setDisable(true);
        totalAmount = 0;
        amountPaid = 0;
    }

    /**
     * Génère un numéro de reçu
     * @return Un numéro de reçu sous forme de chaîne
     */
    public String generateReceiptNumber() {
        return String.format("R%s", receiptCount++);
    }

    /**
     * Recherche un reçu en fonction du numéro fourni
     */
    @FXML public void searchForReceipt() {
        String receiptNumber = receiptNumberTextField.getText();
        if(!receiptNumber.equals("")) {
            if(receiptNumber.matches("^R[0-9]*") && receiptNumber.length() <= 10) {
                ParkingReceipt receipt = getReceipt(receiptNumber);
                if(receipt != null) {
                    currentReceiptObject = receipt;
                    receiptMessageLabel.setText("");
                    displayReceipt();
                    enableFunctionality();
                } else {
                    receiptMessageLabel.setTextFill(Color.RED);
                    receiptMessageLabel.setText("Receipt not found!!");
                    receiptTextArea.setText("");
                }
                receiptNumberTextField.setText("");
            } else {
                displayErrorWindow("Receipt Number must start with 'R' followed by numbers");
                receiptTextArea.setText("");
            }
        } else {
            displayErrorWindow("Receipt number must not be empty!!");
        }
    }

    /**
     * Active ou désactive certaines fonctionnalités en fonction de l'état du reçu
     */
    private void enableFunctionality() {
        if(currentReceiptObject.isTokenised()) {
            exitCarparkButton.setDisable(false);
            paymentButton.setDisable(true);
        } else {
            exitCarparkButton.setDisable(true);
            paymentButton.setDisable(false);
        }
    }

    /**
     * Permet au véhicule de quitter le parking après paiement
     */
    @FXML
    public void exitCarpark() {
        ParkingSpace assignedSpace = currentReceiptObject.getSpace();
        if(assignedSpace != null) {
            main.resetParkingSpace(assignedSpace);
        }
        receipts.remove(currentReceiptObject);
        resetTabToDefault();
        receiptMessageLabel.setText("Thank you and have a nice day!");
    }

    /**
     * Initialise le processus de paiement
     */
    @FXML
    public void initialisePayment() {
        paymentSection.setDisable(false);
        paymentButton.setDisable(true);
        long timeExit = System.currentTimeMillis();
        currentReceiptObject.setTimeExit(timeExit);
        int zone = currentReceiptObject.getSpace().getZone();
        totalAmount = calculateAmount(zone, timeExit);
        totalAmountLabel.setText(String.format("Total amount: %.2f unit(s)", totalAmount));
        amountPaidLabel.setText("Amount paid: 0.00 unit(s)");
    }

    /**
     * Calcule le montant total à payer en fonction de la zone et du temps passé
     */
    private double calculateAmount(int zone, long timeExit) {
        double rate = zoneRates[zone];
        if(currentReceiptObject.getVehicle().hasDisabledCard()) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(currentReceiptObject.getTimeEntered());
            int day = c.get(Calendar.DAY_OF_WEEK);
            if(day == Calendar.SUNDAY) {
                rate = 0;
            } else {
                rate /= 2;
            }
        }
        long timeEntered = currentReceiptObject.getTimeEntered();
        long timeSpent = timeExit - timeEntered;
        long secondsSpent = timeSpent/1000;
        int minutesSpent = (int)(secondsSpent/60);
        int hours = (minutesSpent/60) + 1;
        return rate * hours;
    }

    /**
     * Le montant payé est mis à jour et le message de retour est ajusté
     */
    @FXML
    public void enterAmount() {
        try {
            String amount = amountTextField.getText();
            amountPaid += Double.parseDouble(amount);
            String msg = String.format("Amount paid: %.2f unit(s)", amountPaid);
            amountPaidLabel.setText(msg);
            if(amountPaid >= totalAmount) {
                currentReceiptObject.setTokenised(true);
                paymentSection.setDisable(true);
                exitCarparkButton.setDisable(false);
                currentReceiptObject.setStatus(PaymentStatus.PAID);
                currentReceiptObject.setAmount(totalAmount);
                changeMessageLabel.setText(String.format("Your change: %.2f", Math.abs(totalAmount - amountPaid)));
            }
            amountTextField.setText("");
        } catch (NumberFormatException ex) {
            displayErrorWindow("Please enter numbers only!!");
            amountTextField.setText("");
        }
    }

    /**
     * Met à jour l'affichage du reçu
     */
    private void displayReceipt() {
        String receiptNumber = currentReceiptObject.getReceiptNumber();
        String licensePlateNumber = currentReceiptObject.getVehicle().getLicensePlateNumber();
        String spaceID = currentReceiptObject.getSpace().getSpaceID();
        String timeEntered = convertTimeToString(currentReceiptObject.getTimeEntered());
        String status = currentReceiptObject.getStatus().toString();
        String timeExit = "-";
        String amountPaid = "-";
        if(currentReceiptObject.isTokenised()) {
            timeExit = convertTimeToString(currentReceiptObject.getTimeExit());
            amountPaid = Double.toString(currentReceiptObject.getAmount());
        }
        String msg = String.format("Receipt Number: %s\nIssue To: %s\nSpaceID: %s\nTime Entered: %s\nTimeExit: %s" +
                        "\nStatus: %s\nAmount Paid: %s", receiptNumber, licensePlateNumber, spaceID, timeEntered,
                timeExit, status, amountPaid);
        receiptTextArea.setText(msg);
    }

    /**
     * Recherche un reçu dans la liste en utilisant le numéro de reçu
     */
    private ParkingReceipt getReceipt(String receiptNumber) {
        for(ParkingReceipt receipt : receipts) {
            if(receipt.getReceiptNumber().equals(receiptNumber)) {
                return receipt;
            }
        }
        return null;
    }

    /**
     * Ajoute un nouveau reçu à la liste
     */
    public void addReceiptToList(ParkingReceipt receipt) {
        receipts.add(receipt);
    }

    /**
     * Sauvegarde les reçus dans un fichier JSON
     */
    public void save() {
        GSONHandler.save("parking_receipts.json", receipts);
    }

    /**
     * Charge les reçus depuis un fichier JSON
     */
    public void load() {
        receipts = FXCollections.observableArrayList(
                GSONHandler.loadParkingReceipts("parking_receipts.json"));
        if(!receipts.isEmpty()) {
            String lastReceiptNumber = receipts.get(receipts.size()-1).getReceiptNumber();
            receiptCount = Integer.parseInt(lastReceiptNumber.substring(1));
        }
        zoneRates = GSONHandler.loadZoneRates("zone_rates.json");
    }

    /**
     * Méthode pour afficher un message d'erreur
     */
    private void displayErrorWindow(String message) {
        // Implémentez ici la logique d'affichage de la fenêtre d'erreur
    }

    /**
     * Convertit un temps en chaîne de caractères
     */
    private String convertTimeToString(long time) {
        // Implémentez ici la logique de formatage du temps
        return String.valueOf(time);
    }
}
