package sa4.gestion_parkings.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import sa4.gestion_parkings.model.ParkingSpace;
import sa4.gestion_parkings.model.Vehicle;
import sa4.gestion_parkings.model.VehicleType;
import sa4.gestion_parkings.utils.GSONHandler;

import java.net.URL;
import java.util.ResourceBundle;

public class CarParkController implements Initializable {
    private ApplicationController main;
    private ObservableList<ParkingSpace> carpark = FXCollections.observableArrayList();

    @FXML private TableView<ParkingSpace> carparkTable;
    @FXML private TableColumn<ParkingSpace, Integer> zoneColumn;
    @FXML private TableColumn<ParkingSpace, String> spaceIDColumn;
    @FXML private TableColumn<ParkingSpace, Boolean> availabilityColumn;
    @FXML private TableColumn<ParkingSpace, Vehicle> vehicleColumn;

    private static final String CARPARK_DATA_FILE = "carpark_data.json";

    public void init(ApplicationController applicationController) {
        main = applicationController;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        zoneColumn.setCellValueFactory(new PropertyValueFactory<>("zone"));
        spaceIDColumn.setCellValueFactory(new PropertyValueFactory<>("spaceID"));
        availabilityColumn.setCellValueFactory(new PropertyValueFactory<>("availability"));
        vehicleColumn.setCellValueFactory(new PropertyValueFactory<>("vehicle"));
    }

    public void resetParkingSpace(ParkingSpace space) {
        for (ParkingSpace s : carpark) {
            if (s.getSpaceID().equals(space.getSpaceID())) {
                s.setVehicle(null);
                s.setAvailability(true);
                carparkTable.refresh();
            }
        }
    }

    public ParkingSpace setVehicleToSpace(Vehicle vehicle) {
        int zone = getZone(vehicle.getVehicleType());
        ParkingSpace space = getParkingSpace(zone);
        if (space != null) {
            space.setVehicle(vehicle);
            space.setAvailability(false);
            carparkTable.refresh();
            return space;
        }
        return null;
    }

    private ParkingSpace getParkingSpace(int zone) {
        for (ParkingSpace space : carpark) {
            if (space.getZone() == zone && space.isAvailability()) {
                return space;
            }
        }
        return null;
    }

    private int getZone(VehicleType type) {
        return switch (type) {
            case STANDARD -> checkForStandard();
            case HIGHER -> 1;
            case LONGER -> 2;
            case COACH -> 3;
            default -> 5;
        };
    }

    private int checkForStandard() {
        for (int i = 0; i < 2; i++) {
            if (carpark.get(i).isAvailability()) {
                return 1;
            }
        }
        return 4;
    }

    public void printCarpark() {
        carpark.forEach(System.out::println);
    }

    public void save() {
        GSONHandler.save(CARPARK_DATA_FILE, carpark);
    }

    public void load() {
        carpark = FXCollections.observableArrayList(GSONHandler.loadCarpark(CARPARK_DATA_FILE));
        if (carpark.isEmpty()) {
            for (int zone = 1; zone < 6; zone++) {
                for (int j = 0; j < 2; j++) {
                    String id = String.format("%s%03d", zone, j);
                    ParkingSpace space = new ParkingSpace(zone, id);
                    carpark.add(space);
                }
            }
        }
        carparkTable.setItems(carpark);
        carparkTable.refresh();
    }
}
