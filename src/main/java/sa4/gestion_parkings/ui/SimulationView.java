package sa4.gestion_parkings.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sa4.gestion_parkings.core.ChargeurVehicules;
import sa4.gestion_parkings.core.Facture;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.ResultatEntree;
import sa4.gestion_parkings.core.TypePlace;
import sa4.gestion_parkings.core.Vehicule;
import sa4.gestion_parkings.core.negotiation.StrategieNegociation;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tableau de bord temps réel d'une ville : deux parkings visualisés en grilles,
 * compteurs de capacité, contrôles de simulation (arrivées, départs, vitesse),
 * recherche par plaque et statistiques d'occupation.
 *
 * <p>Les fils de simulation (arrivées et départs) ne touchent jamais la scène :
 * ils mutent uniquement le modèle thread-safe {@link Parking} puis demandent un
 * rafraîchissement via {@link Platform#runLater(Runnable)}.</p>
 */
public class SimulationView {

    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final long DELAI_ARRIVEE_MS = 1500;
    private static final long DELAI_DEPART_MS = 4000;

    private final String nomVille;
    private final Parking parking1;
    private final Parking parking2;
    private final List<Parking> parkings;

    private final GrilleParking grille1;
    private final GrilleParking grille2;
    private final Label statut = new Label("Simulation prête. Cliquez sur Démarrer.");
    private final Label revenus = new Label();

    private final XYChart.Series<String, Number> serieP1 = new XYChart.Series<>();
    private final XYChart.Series<String, Number> serieP2 = new XYChart.Series<>();

    private final List<String> plaquesStationnees = new CopyOnWriteArrayList<>();
    private final AtomicBoolean simulationActive = new AtomicBoolean(false);
    private volatile double multiplicateurVitesse = 1.0;
    private final Random alea = new Random();
    private Thread filArrivees;
    private Thread filDeparts;

    public SimulationView(String nomVille, StrategieNegociation strategieP1,
                          StrategieNegociation strategieP2) {
        this.nomVille = nomVille;
        this.parking1 = Parking.creerParDefaut("P1 — Centre", 5, 8, strategieP1, new Tarification(10.0));
        this.parking2 = Parking.creerParDefaut("P2 — Périphérie", 5, 8, strategieP2, new Tarification(7.0));
        this.parkings = List.of(parking1, parking2);
        this.grille1 = new GrilleParking(parking1);
        this.grille2 = new GrilleParking(parking2);
        serieP1.setName(parking1.getNom());
        serieP2.setName(parking2.getNom());
    }

    /** Installe le tableau de bord dans la fenêtre donnée. */
    public void afficher(Stage stage, Runnable retourCarte) {
        BorderPane racine = new BorderPane();
        racine.setTop(construireEntete(retourCarte));

        HBox centre = new HBox(20, grille1, grille2);
        centre.setPadding(new Insets(20));
        centre.setAlignment(Pos.TOP_CENTER);
        racine.setCenter(centre);

        racine.setRight(construirePanneauControle());

        statut.getStyleClass().add("etiquette-statut");
        statut.setMaxWidth(Double.MAX_VALUE);
        racine.setBottom(statut);

        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(racine, 1280, 800);
            stage.setScene(scene);
        } else {
            scene.setRoot(racine);
        }
        scene.getStylesheets().add(feuilleDeStyle());
        stage.setTitle("Parkings intelligents — " + nomVille);
        stage.setOnCloseRequest(e -> arreterSimulation());
    }

    static String feuilleDeStyle() {
        return SimulationView.class.getResource("/styles/theme.css").toExternalForm();
    }

    private HBox construireEntete(Runnable retourCarte) {
        Label titre = new Label(nomVille + " · Supervision des parkings");
        titre.getStyleClass().add("titre-entete");

        revenus.getStyleClass().add("compteur-capacite");

        Button retour = new Button("← Carte");
        retour.setOnAction(e -> {
            arreterSimulation();
            retourCarte.run();
        });

        Region ressort = new Region();
        HBox.setHgrow(ressort, Priority.ALWAYS);
        HBox entete = new HBox(16, retour, titre, ressort, revenus);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.getStyleClass().add("barre-entete");
        return entete;
    }

    private VBox construirePanneauControle() {
        Button demarrer = new Button("▶ Démarrer la simulation");
        demarrer.getStyleClass().add("bouton-principal");
        demarrer.setMaxWidth(Double.MAX_VALUE);
        demarrer.setOnAction(e -> {
            if (simulationActive.get()) {
                arreterSimulation();
                demarrer.setText("▶ Démarrer la simulation");
            } else {
                demarrerSimulation();
                demarrer.setText("⏸ Mettre en pause");
            }
        });

        Button arriveeManuelle = new Button("+ Arrivée d'un véhicule");
        arriveeManuelle.setMaxWidth(Double.MAX_VALUE);
        arriveeManuelle.setOnAction(e -> new Thread(() -> traiterArrivee(vehiculeAleatoire()),
                "arrivee-manuelle").start());

        Button departManuel = new Button("− Départ d'un véhicule");
        departManuel.getStyleClass().add("bouton-danger");
        departManuel.setMaxWidth(Double.MAX_VALUE);
        departManuel.setOnAction(e -> new Thread(this::traiterDepartAleatoire,
                "depart-manuel").start());

        TextField recherche = new TextField();
        recherche.setPromptText("Plaque (ex. QR034WX)");
        Button chercher = new Button("🔍 Rechercher");
        chercher.setMaxWidth(Double.MAX_VALUE);
        chercher.setOnAction(e -> rechercherPlaque(recherche.getText()));
        recherche.setOnAction(chercher.getOnAction()::handle);

        Button statistiques = new Button("📊 Statistiques");
        statistiques.setMaxWidth(Double.MAX_VALUE);
        statistiques.setOnAction(e -> afficherStatistiques());

        Label etiquetteVitesse = new Label("Vitesse : x1,0");
        etiquetteVitesse.getStyleClass().add("titre-section");
        Slider vitesse = new Slider(0.5, 16, 1);
        vitesse.valueProperty().addListener((obs, avant, apres) -> {
            multiplicateurVitesse = apres.doubleValue();
            etiquetteVitesse.setText(String.format(Locale.FRANCE, "Vitesse : x%.1f", apres.doubleValue()));
        });

        Label titreSimulation = new Label("SIMULATION");
        titreSimulation.getStyleClass().add("titre-section");
        Label titreActions = new Label("ACTIONS");
        titreActions.getStyleClass().add("titre-section");
        Label titreRecherche = new Label("RECHERCHE VÉHICULE");
        titreRecherche.getStyleClass().add("titre-section");

        VBox panneau = new VBox(10,
                titreSimulation, demarrer, etiquetteVitesse, vitesse,
                titreActions, arriveeManuelle, departManuel, statistiques,
                titreRecherche, recherche, chercher);
        panneau.getStyleClass().add("panneau-controle");
        panneau.setPrefWidth(260);
        return panneau;
    }

    // ------------------------------------------------------------------
    // Simulation
    // ------------------------------------------------------------------

    private void demarrerSimulation() {
        if (!simulationActive.compareAndSet(false, true)) {
            return;
        }
        filArrivees = new Thread(this::boucleArrivees, "simulation-arrivees");
        filArrivees.setDaemon(true);
        filArrivees.start();

        filDeparts = new Thread(this::boucleDeparts, "simulation-departs");
        filDeparts.setDaemon(true);
        filDeparts.start();
        annoncer("Simulation démarrée.");
    }

    private void arreterSimulation() {
        simulationActive.set(false);
        if (filArrivees != null) {
            filArrivees.interrupt();
        }
        if (filDeparts != null) {
            filDeparts.interrupt();
        }
    }

    private void boucleArrivees() {
        List<Vehicule> vehicules = new ArrayList<>(ChargeurVehicules.depuisRessource("/data/vehicules.txt"));
        int index = 0;
        while (simulationActive.get()) {
            Vehicule vehicule = vehicules.isEmpty() || index >= vehicules.size()
                    ? vehiculeAleatoire()
                    : vehicules.get(index++);
            traiterArrivee(vehicule);
            if (!attendre(DELAI_ARRIVEE_MS)) {
                return;
            }
        }
    }

    private void boucleDeparts() {
        while (simulationActive.get()) {
            if (!attendre(DELAI_DEPART_MS)) {
                return;
            }
            traiterDepartAleatoire();
        }
    }

    /** Attend le délai donné, ajusté par la vitesse ; renvoie false si interrompu. */
    private boolean attendre(long delaiBaseMs) {
        try {
            Thread.sleep((long) Math.max(10, delaiBaseMs / multiplicateurVitesse));
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Routage : le véhicule tente d'abord le parking le moins chargé
     * (équilibrage), puis l'autre en repli.
     */
    private void traiterArrivee(Vehicule vehicule) {
        List<Parking> parOccupation = parkings.stream()
                .sorted((a, b) -> Double.compare(a.getTauxOccupation(), b.getTauxOccupation()))
                .toList();

        for (Parking parking : parOccupation) {
            ResultatEntree resultat = parking.entrer(vehicule, LocalDateTime.now());
            if (resultat.estAccepte()) {
                plaquesStationnees.add(vehicule.getImmatriculation());
                annoncer("🚗 " + vehicule.getImmatriculation() + " garé dans " + parking.getNom()
                        + " à " + String.format(Locale.FRANCE, "%.2f", resultat.ticket().orElseThrow().tarifHoraire())
                        + " €/h");
                rafraichirVue();
                return;
            }
            if (resultat.statut() == ResultatEntree.Statut.DEJA_STATIONNE) {
                return;
            }
        }
        annoncer("❌ " + vehicule.getImmatriculation() + " repart : aucun parking disponible ou négociation échouée.");
        rafraichirVue();
    }

    private void traiterDepartAleatoire() {
        if (plaquesStationnees.isEmpty()) {
            return;
        }
        String plaque = plaquesStationnees.remove(alea.nextInt(plaquesStationnees.size()));
        for (Parking parking : parkings) {
            Optional<Facture> facture = parking.sortir(plaque, LocalDateTime.now());
            if (facture.isPresent()) {
                annoncer("🏁 " + plaque + " quitte " + parking.getNom() + " ; facture : "
                        + String.format(Locale.FRANCE, "%.2f", facture.get().montant()) + " €");
                rafraichirVue();
                return;
            }
        }
    }

    private Vehicule vehiculeAleatoire() {
        String plaque = String.format("%c%c%03d%c%c",
                lettre(), lettre(), alea.nextInt(1000), lettre(), lettre());
        TypePlace besoin = switch (alea.nextInt(10)) {
            case 0 -> TypePlace.VIP;
            case 1 -> TypePlace.HANDICAPE;
            case 2, 3 -> TypePlace.ELECTRIQUE;
            default -> TypePlace.STANDARD;
        };
        return new Vehicule(plaque, alea.nextBoolean(), 4 + alea.nextDouble() * 8, besoin);
    }

    private char lettre() {
        return (char) ('A' + alea.nextInt(26));
    }

    // ------------------------------------------------------------------
    // Interface
    // ------------------------------------------------------------------

    private void rechercherPlaque(String plaque) {
        if (plaque == null || plaque.isBlank()) {
            annoncer("Saisissez une plaque à rechercher.");
            return;
        }
        for (Parking parking : parkings) {
            Optional<Parking.EtatPlace> place = parking.rechercherParPlaque(plaque);
            if (place.isPresent()) {
                annoncer("🔍 " + plaque.trim().toUpperCase() + " est garé dans " + parking.getNom()
                        + ", place " + place.get().id() + " (rangée " + place.get().rangee()
                        + ", colonne " + place.get().colonne() + ", "
                        + place.get().type().getLibelle() + ")");
                return;
            }
        }
        annoncer("🔍 Aucun véhicule avec la plaque " + plaque.trim().toUpperCase() + " n'est stationné.");
    }

    private void afficherStatistiques() {
        Stage fenetre = new Stage();
        fenetre.initModality(Modality.NONE);
        fenetre.setTitle("Statistiques — " + nomVille);

        CategoryAxis axeTemps = new CategoryAxis();
        axeTemps.setLabel("Heure");
        NumberAxis axeTaux = new NumberAxis(0, 100, 10);
        axeTaux.setLabel("Taux d'occupation (%)");

        LineChart<String, Number> graphe = new LineChart<>(axeTemps, axeTaux);
        graphe.setTitle("Évolution du taux d'occupation");
        graphe.setAnimated(false);
        graphe.getData().add(serieP1);
        graphe.getData().add(serieP2);

        Label bilan = new Label(bilanTextuel());
        bilan.getStyleClass().add("etiquette-statut");
        bilan.setWrapText(true);

        VBox contenu = new VBox(12, graphe, bilan);
        contenu.setPadding(new Insets(16));

        Scene scene = new Scene(contenu, 640, 520);
        scene.getStylesheets().add(feuilleDeStyle());
        fenetre.setScene(scene);
        fenetre.setOnCloseRequest(e -> {
            graphe.getData().clear(); // libère les séries pour la prochaine ouverture
        });
        fenetre.show();
    }

    private String bilanTextuel() {
        StringBuilder texte = new StringBuilder();
        for (Parking parking : parkings) {
            texte.append(String.format(Locale.FRANCE,
                    "%s : %d entrées, %d sorties, %d refus, revenus %.2f €%n",
                    parking.getNom(), parking.getTotalEntrees(), parking.getTotalSorties(),
                    parking.getTotalRefus(), parking.getRevenusTotaux()));
        }
        return texte.toString();
    }

    private void annoncer(String message) {
        Platform.runLater(() -> statut.setText(message));
    }

    private void rafraichirVue() {
        String heure = LocalTime.now().format(FORMAT_HEURE);
        Platform.runLater(() -> {
            grille1.rafraichir();
            grille2.rafraichir();
            revenus.setText(String.format(Locale.FRANCE, "Revenus cumulés : %.2f €",
                    parking1.getRevenusTotaux() + parking2.getRevenusTotaux()));
            serieP1.getData().add(new XYChart.Data<>(heure, parking1.getTauxOccupation() * 100));
            serieP2.getData().add(new XYChart.Data<>(heure, parking2.getTauxOccupation() * 100));
            // Fenêtre glissante pour garder le graphe lisible
            if (serieP1.getData().size() > 60) {
                serieP1.getData().remove(0);
                serieP2.getData().remove(0);
            }
        });
    }
}
