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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import sa4.gestion_parkings.core.ChargeurVehicules;
import sa4.gestion_parkings.core.Facture;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.ResultatEntree;
import sa4.gestion_parkings.core.Ticket;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Supervision animée d'un parking : plan 2D avec voitures en mouvement
 * ({@link ParkingAnimationPane}), contrôles de simulation, sélection d'un
 * véhicule au clic, recherche par plaque et statistiques d'occupation.
 *
 * <p>Règle de concurrence : les fils de simulation ne touchent que le modèle
 * thread-safe {@link Parking} ; toute modification visuelle (sprites,
 * compteurs, graphe) passe par {@link Platform#runLater(Runnable)}.</p>
 */
public class SimulationView {

    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final long DELAI_ARRIVEE_MS = 2600;
    private static final long DELAI_DEPART_MS = 6000;

    private final String nomVille;
    private final Parking parking;
    private final ParkingAnimationPane plan;

    private final Label statut = new Label("Simulation prête : utilisez les contrôles à droite.");
    private final Label occupation = new Label("0 %");
    private final Label revenus = new Label("0,00 €");
    private final Label kpiRefus = new Label("0");
    private final Label kpiActifs = new Label("0");
    private final javafx.scene.shape.Rectangle barreSaturation = new javafx.scene.shape.Rectangle(0, 7);
    private final javafx.scene.shape.Rectangle fondSaturation = new javafx.scene.shape.Rectangle(150, 7);
    private final javafx.scene.control.ListView<String> journal = new javafx.scene.control.ListView<>();
    private final XYChart.Series<String, Number> serieOccupation = new XYChart.Series<>();

    // Gamification : caisse animée, paliers, succès, surge pricing
    private final javafx.beans.property.SimpleDoubleProperty caisseAffichee =
            new javafx.beans.property.SimpleDoubleProperty(0);
    private final Label palier = new Label();
    private final Label listeSucces = new Label("Aucun succès débloqué");
    private final java.util.Set<String> succesDebloques = ConcurrentHashMap.newKeySet();
    private final java.util.concurrent.atomic.AtomicInteger arriveesSansRefus =
            new java.util.concurrent.atomic.AtomicInteger();
    private HBox hud;
    private volatile boolean surgeActif;

    // Détail du véhicule sélectionné
    private final Label detailPlaque = new Label("Cliquez sur une voiture garée");
    private final Label detailArrivee = new Label();
    private final Label detailAbonne = new Label();
    private final Label detailCout = new Label();
    private final Button boutonSortirSelection = new Button("Faire sortir cette voiture");
    private String plaqueSelectionnee;

    /** Registre des véhicules connus, partagé entre fils de simulation et UI. */
    private final ConcurrentHashMap<String, Vehicule> registre = new ConcurrentHashMap<>();
    /** Plaques dont l'animation d'arrivée est terminée (mutée sur le fil FX). */
    private final CopyOnWriteArrayList<String> garees = new CopyOnWriteArrayList<>();

    private final AtomicBoolean simulationActive = new AtomicBoolean(false);
    private volatile double multiplicateurVitesse = 1.0;
    private final Random alea = new Random();
    private Thread filArrivees;
    private Thread filDeparts;

    public SimulationView(String nomVille, StrategieNegociation strategie) {
        this.nomVille = nomVille;
        this.parking = Parking.creerParDefaut("Parking " + nomVille, 4, 6,
                strategie, new Tarification(10.0));
        this.plan = new ParkingAnimationPane(parking);
        this.plan.setOnVoitureCliquee(this::selectionnerVoiture);
        serieOccupation.setName(parking.getNom());
    }

    /** Installe le tableau de bord dans la fenêtre donnée. */
    /** Parking supervisé (exposé pour les métriques de l'écran d'accueil). */
    public Parking getParking() {
        return parking;
    }

    public void afficher(Stage stage, Runnable retourCarte) {
        BorderPane racine = new BorderPane();
        racine.setTop(new VBox(construireEntete(retourCarte), construireHud()));

        StackPane centre = new StackPane(plan);
        centre.setPadding(new Insets(10));
        ScrollPane defilement = new ScrollPane(centre);
        defilement.setFitToWidth(true);
        defilement.setFitToHeight(true);
        defilement.setStyle("-fx-background-color: transparent;");
        racine.setCenter(defilement);

        racine.setRight(construirePanneauControle());

        statut.getStyleClass().add("etiquette-statut");
        statut.setMaxWidth(Double.MAX_VALUE);
        racine.setBottom(new VBox(construireSuperPouvoirs(), statut));

        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(racine, 1280, 800);
            stage.setScene(scene);
        } else {
            scene.setRoot(racine);
        }
        if (!scene.getStylesheets().contains(feuilleDeStyle())) {
            scene.getStylesheets().add(feuilleDeStyle());
        }
        stage.setTitle("Parkings intelligents — " + nomVille);
        stage.setOnCloseRequest(e -> arreterSimulation());
        rafraichirCompteurs();
    }

    static String feuilleDeStyle() {
        return SimulationView.class.getResource("/styles/theme.css").toExternalForm();
    }

    // ------------------------------------------------------------------
    // Construction de l'interface
    // ------------------------------------------------------------------

    private HBox construireEntete(Runnable retourCarte) {
        Label titre = new Label(nomVille + " · Plan du parking en direct");
        titre.getStyleClass().add("titre-entete");

        Label badge = new Label("● Temps réel");
        badge.getStyleClass().addAll("badge", "badge-vert");

        Button retour = new Button("← Accueil");
        retour.setOnAction(e -> {
            arreterSimulation();
            retourCarte.run();
        });

        Region ressort = new Region();
        HBox.setHgrow(ressort, Priority.ALWAYS);
        HBox entete = new HBox(16, retour, titre, ressort, badge);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.getStyleClass().add("barre-entete");
        return entete;
    }

    /** Barre de métriques KPI : occupation, revenus, refus, véhicules actifs. */
    private HBox construireHud() {
        fondSaturation.setFill(javafx.scene.paint.Color.web("#0B1322"));
        fondSaturation.setArcWidth(7);
        fondSaturation.setArcHeight(7);
        barreSaturation.setArcWidth(7);
        barreSaturation.setArcHeight(7);
        StackPane jauge = new StackPane(fondSaturation, barreSaturation);
        StackPane.setAlignment(barreSaturation, Pos.CENTER_LEFT);

        // Jauge « combo » arcade avec paliers de saturation
        palier.getStyleClass().add("kpi-libelle");
        VBox jaugeEtPalier = new VBox(3, jauge, palier);

        // Caisse animée : le montant affiché s'incrémente en douceur
        caisseAffichee.addListener((obs, avant, apres) ->
                revenus.setText(String.format(Locale.FRANCE, "%.2f €", apres.doubleValue())));

        hud = new HBox(12,
                carteKpi(occupation, "TAUX D'OCCUPATION", jaugeEtPalier),
                carteKpi(revenus, "CAISSE (€)", null),
                carteKpi(kpiRefus, "REFUS D'ENTRÉE", null),
                carteKpi(kpiActifs, "VÉHICULES ACTIFS", null));
        hud.setPadding(new Insets(12, 20, 4, 20));
        hud.setAlignment(Pos.CENTER_LEFT);
        return hud;
    }

    /** Barre d'actions spéciales avec temps de recharge visuel. */
    private HBox construireSuperPouvoirs() {
        HBox barre = new HBox(10,
                pouvoir("⚡ Rush Hour", 15, this::rushHour),
                pouvoir("👑 Arrivée Super-VIP", 10, this::arriveeSuperVip),
                pouvoir("🚨 Évacuation Express", 20,
                        () -> new Thread(this::viderParking, "evacuation").start()),
                pouvoir("📈 Surge Pricing x2", 30, this::surgePricing),
                pouvoir("🧹 Nettoyage & Maintenance", 25, this::nettoyageMaintenance));
        barre.setPadding(new Insets(8, 20, 8, 20));
        barre.setAlignment(Pos.CENTER);
        return barre;
    }

    private Button pouvoir(String libelle, int cooldownSecondes, Runnable action) {
        Button bouton = new Button(libelle);
        bouton.getStyleClass().add("superpouvoir");
        bouton.setOnAction(e -> {
            action.run();
            bouton.setDisable(true);
            javafx.animation.Timeline decompte = new javafx.animation.Timeline();
            for (int s = 1; s <= cooldownSecondes; s++) {
                int restant = cooldownSecondes - s;
                decompte.getKeyFrames().add(new javafx.animation.KeyFrame(
                        Duration.seconds(s), ev -> bouton.setText(
                                restant > 0 ? libelle + " (" + restant + "s)" : libelle)));
            }
            decompte.setOnFinished(ev -> bouton.setDisable(false));
            decompte.play();
            bouton.setText(libelle + " (" + cooldownSecondes + "s)");
        });
        return bouton;
    }

    // ------------------------------------------------------------------
    // Super-pouvoirs
    // ------------------------------------------------------------------

    /** Vague de 5 à 10 arrivées enchaînées. */
    private void rushHour() {
        int vague = 5 + alea.nextInt(6);
        annoncer("⚡ Rush Hour : vague de " + vague + " véhicules !");
        new Thread(() -> {
            for (int i = 0; i < vague; i++) {
                traiterArrivee(vehiculeAleatoire());
                if (!attendre(500)) {
                    return;
                }
            }
        }, "rush-hour").start();
    }

    /** Limousine dorée avec négociation à fort enjeu. */
    private void arriveeSuperVip() {
        String plaque = "LIMO" + String.format("%03d", alea.nextInt(1000)) + lettre() + lettre();
        Vehicule limousine = new Vehicule(plaque, false, 25 + alea.nextDouble() * 15, TypePlace.VIP);
        annoncer("👑 Arrivée Super-VIP : " + plaque + " (offre "
                + String.format(Locale.FRANCE, "%.2f", limousine.getPrixPropose()) + " €) !");
        new Thread(() -> traiterArrivee(limousine), "super-vip").start();
    }

    /** Tarifs doublés pendant 20 secondes, alerte dorée sur le HUD. */
    private void surgePricing() {
        if (surgeActif) {
            return;
        }
        surgeActif = true;
        parking.getTarification().setMultiplicateurExceptionnel(2.0);
        hud.getStyleClass().add("hud-surge");
        annoncer("📈 SURGE PRICING x2 actif pendant 20 secondes !");
        plan.texteFlottantCentre("📈 SURGE x2 !", javafx.scene.paint.Color.web("#FFD700"));

        javafx.animation.PauseTransition fin = new javafx.animation.PauseTransition(Duration.seconds(20));
        fin.setOnFinished(e -> {
            parking.getTarification().setMultiplicateurExceptionnel(1.0);
            hud.getStyleClass().remove("hud-surge");
            surgeActif = false;
            annoncer("📉 Fin du surge pricing : tarifs normaux rétablis.");
        });
        fin.play();
    }

    /** Balayage laser puis remise à zéro instantanée du parking (encaissement). */
    private void nettoyageMaintenance() {
        annoncer("🧹 Maintenance : balayage laser en cours…");
        new Thread(() -> {
            List<String> aSortir = new ArrayList<>(garees);
            garees.removeAll(aSortir);
            double total = 0;
            for (String plaque : aSortir) {
                total += parking.sortir(plaque, LocalDateTime.now())
                        .map(Facture::montant).orElse(0.0);
            }
            double encaissement = total;
            Platform.runLater(() -> plan.balayageLaser(() -> {
                plan.viderInstantane();
                effacerSelection();
                if (encaissement > 0) {
                    plan.texteFlottantCentre(String.format(Locale.FRANCE,
                            "+%.2f € [MAINTENANCE]", encaissement),
                            javafx.scene.paint.Color.web("#39FF88"));
                }
                annoncer("🧹 Maintenance terminée : " + aSortir.size()
                        + " véhicules évacués, +"
                        + String.format(Locale.FRANCE, "%.2f", encaissement) + " € encaissés.");
                verifierSucces();
                rafraichirCompteurs();
            }));
        }, "maintenance").start();
    }

    private VBox carteKpi(Label valeur, String libelle, javafx.scene.Node extra) {
        valeur.getStyleClass().add("kpi-valeur");
        Label texte = new Label(libelle);
        texte.getStyleClass().add("kpi-libelle");
        VBox carte = extra == null
                ? new VBox(2, valeur, texte)
                : new VBox(4, valeur, extra, texte);
        carte.getStyleClass().add("kpi-carte");
        carte.setPrefWidth(190);
        return carte;
    }

    private VBox construirePanneauControle() {
        Button demarrer = new Button("▶ Démarrer le trafic");
        demarrer.getStyleClass().add("bouton-principal");
        demarrer.setMaxWidth(Double.MAX_VALUE);
        demarrer.setOnAction(e -> {
            if (simulationActive.get()) {
                arreterSimulation();
                demarrer.setText("▶ Démarrer le trafic");
            } else {
                demarrerSimulation();
                demarrer.setText("⏸ Suspendre le trafic");
            }
        });

        Label etiquetteVitesse = new Label("Vitesse : x1,0");
        etiquetteVitesse.getStyleClass().add("titre-section");
        Slider vitesse = new Slider(0.5, 4, 1);
        vitesse.setMajorTickUnit(0.5);
        vitesse.setBlockIncrement(0.5);
        vitesse.setSnapToTicks(true);
        vitesse.valueProperty().addListener((obs, avant, apres) -> {
            multiplicateurVitesse = apres.doubleValue();
            etiquetteVitesse.setText(String.format(Locale.FRANCE, "Vitesse : x%.1f", apres.doubleValue()));
            plan.setVitesse(apres.doubleValue());
        });

        Button entree = new Button("🚗 Faire entrer un véhicule");
        entree.setMaxWidth(Double.MAX_VALUE);
        entree.setOnAction(e -> new Thread(() -> traiterArrivee(vehiculeAleatoire()),
                "arrivee-manuelle").start());

        Button liberer = new Button("🅿 Libérer une place aléatoire");
        liberer.setMaxWidth(Double.MAX_VALUE);
        liberer.setOnAction(e -> new Thread(this::traiterDepartAleatoire,
                "depart-manuel").start());

        Button vider = new Button("🧹 Vider le parking");
        vider.getStyleClass().add("bouton-danger");
        vider.setMaxWidth(Double.MAX_VALUE);
        vider.setOnAction(e -> new Thread(this::viderParking, "vider-parking").start());

        Button statistiques = new Button("📊 Statistiques");
        statistiques.setMaxWidth(Double.MAX_VALUE);
        statistiques.setOnAction(e -> afficherStatistiques());

        TextField recherche = new TextField();
        recherche.setPromptText("Plaque (ex. QR034WX)");
        Button chercher = new Button("🔍 Rechercher");
        chercher.setMaxWidth(Double.MAX_VALUE);
        chercher.setOnAction(e -> rechercherPlaque(recherche.getText()));
        recherche.setOnAction(chercher.getOnAction()::handle);

        // Inspecteur « verre dépoli » du véhicule sélectionné
        detailPlaque.getStyleClass().add("nom-parking");
        detailArrivee.getStyleClass().add("compteur-capacite");
        detailAbonne.getStyleClass().add("compteur-capacite");
        detailCout.getStyleClass().add("compteur-capacite");
        boutonSortirSelection.setText("Déloger / Facturer");
        boutonSortirSelection.getStyleClass().add("bouton-danger");
        boutonSortirSelection.setMaxWidth(Double.MAX_VALUE);
        boutonSortirSelection.setDisable(true);
        boutonSortirSelection.setOnAction(e -> {
            String plaque = plaqueSelectionnee;
            if (plaque != null) {
                new Thread(() -> traiterDepart(plaque), "depart-selection").start();
            }
        });
        VBox inspecteur = new VBox(6, detailPlaque, detailArrivee, detailAbonne,
                detailCout, boutonSortirSelection);
        inspecteur.getStyleClass().add("inspecteur");

        // Fil d'actualité en direct
        journal.getStyleClass().add("journal");
        journal.setPrefHeight(160);
        journal.setFocusTraversable(false);
        journal.setPlaceholder(new Label("Aucun événement pour l'instant"));

        listeSucces.getStyleClass().add("compteur-capacite");
        listeSucces.setWrapText(true);

        VBox panneau = new VBox(10,
                titreSection("SIMULATION"), demarrer, etiquetteVitesse, vitesse,
                titreSection("ACTIONS"), entree, liberer, vider, statistiques,
                titreSection("RECHERCHE VÉHICULE"), recherche, chercher,
                titreSection("VÉHICULE SÉLECTIONNÉ"), inspecteur,
                titreSection("SUCCÈS"), listeSucces,
                titreSection("JOURNAL D'ACTIVITÉ"), journal);
        panneau.getStyleClass().add("panneau-controle");
        panneau.setPrefWidth(290);
        ScrollPane defilement = new ScrollPane(panneau);
        defilement.setFitToWidth(true);
        defilement.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox conteneur = new VBox(defilement);
        VBox.setVgrow(defilement, Priority.ALWAYS);
        return conteneur;
    }

    private Label titreSection(String texte) {
        Label etiquette = new Label(texte);
        etiquette.getStyleClass().add("titre-section");
        return etiquette;
    }

    // ------------------------------------------------------------------
    // Simulation automatique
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
        annoncer("Trafic automatique démarré.");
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

    private boolean attendre(long delaiBaseMs) {
        try {
            Thread.sleep((long) Math.max(10, delaiBaseMs / multiplicateurVitesse));
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Entrées / sorties (fils de travail : modèle d'abord, visuel ensuite)
    // ------------------------------------------------------------------

    private void traiterArrivee(Vehicule vehicule) {
        ResultatEntree resultat = parking.entrer(vehicule, LocalDateTime.now());
        Platform.runLater(() -> {
            if (resultat.estAccepte()) {
                Ticket ticket = resultat.ticket().orElseThrow();
                registre.put(vehicule.getImmatriculation(), vehicule);
                plan.animerArrivee(vehicule, ticket.idPlace(), () -> {
                    garees.add(vehicule.getImmatriculation());
                    annoncer("🚗 " + vehicule.getImmatriculation() + " garé place "
                            + String.format("%02d", ticket.idPlace()) + " à "
                            + String.format(Locale.FRANCE, "%.2f", ticket.tarifHoraire()) + " €/h");
                    rafraichirCompteurs();
                });
                arriveesSansRefus.incrementAndGet();
                if (vehicule.getBesoinPlace() == TypePlace.VIP) {
                    debloquerSucces("Premier VIP garé");
                }
                verifierSucces();
                rafraichirCompteurs();
            } else if (resultat.statut() == ResultatEntree.Statut.DEJA_STATIONNE) {
                annoncer("⚠ " + vehicule.getImmatriculation() + " est déjà stationné.");
            } else {
                arriveesSansRefus.set(0);
                plan.animerRefus(vehicule);
                plan.texteFlottantEntree(
                        resultat.statut() == ResultatEntree.Statut.PARKING_PLEIN
                                ? "COMPLET !" : "NÉGOCIATION ÉCHOUÉE !",
                        javafx.scene.paint.Color.web("#EF4444"));
                annoncer("❌ " + vehicule.getImmatriculation() + " refusé : "
                        + (resultat.statut() == ResultatEntree.Statut.PARKING_PLEIN
                        ? "parking complet" : "négociation échouée"));
                rafraichirCompteurs();
            }
        });
    }

    private void traiterDepartAleatoire() {
        if (garees.isEmpty()) {
            return;
        }
        traiterDepart(garees.get(alea.nextInt(garees.size())));
    }

    private void traiterDepart(String plaque) {
        if (!garees.remove(plaque)) {
            return; // déjà en train de sortir
        }
        Optional<Facture> facture = parking.sortir(plaque, LocalDateTime.now());
        Platform.runLater(() -> {
            if (plaque.equals(plaqueSelectionnee)) {
                effacerSelection();
            }
            boolean vip = registre.get(plaque) != null
                    && registre.get(plaque).getBesoinPlace() == TypePlace.VIP;
            plan.animerDepart(plaque, () -> {
                facture.ifPresent(f -> {
                    plan.texteFlottantSortie(String.format(Locale.FRANCE, "+%.2f €%s",
                                    f.montant(), vip ? " [VIP !]" : ""),
                            javafx.scene.paint.Color.web(vip ? "#FFD700" : "#39FF88"));
                    annoncer("🏁 " + plaque + " a quitté le parking ; facture : "
                            + String.format(Locale.FRANCE, "%.2f", f.montant()) + " €");
                });
                verifierSucces();
                rafraichirCompteurs();
            });
            rafraichirCompteurs();
        });
    }

    private void viderParking() {
        List<String> aSortir = new ArrayList<>(garees);
        if (aSortir.isEmpty()) {
            annoncer("Le parking est déjà vide.");
            return;
        }
        annoncer("🧹 Évacuation de " + aSortir.size() + " véhicules…");
        for (String plaque : aSortir) {
            traiterDepart(plaque);
            try {
                Thread.sleep((long) (400 / multiplicateurVitesse));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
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
    // Sélection, recherche, statistiques (fil JavaFX)
    // ------------------------------------------------------------------

    private void selectionnerVoiture(String plaque) {
        Optional<Ticket> ticket = parking.ticketDe(plaque);
        if (ticket.isEmpty()) {
            return; // la voiture est en manœuvre d'entrée ou de sortie
        }
        plaqueSelectionnee = plaque;
        Vehicule vehicule = registre.get(plaque);
        double coutCourant = parking.getTarification().montantDu(
                ticket.get().tarifHoraire(), ticket.get().heureEntree(), LocalDateTime.now());

        detailPlaque.setText("🚗 " + plaque);
        detailArrivee.setText("Arrivée : " + ticket.get().heureEntree().format(FORMAT_HEURE));
        detailAbonne.setText("Abonné : "
                + (vehicule != null && vehicule.isAbonne() ? "oui" : "non"));
        detailCout.setText(String.format(Locale.FRANCE,
                "Coût en cours : %.2f € (%.2f €/h)", coutCourant, ticket.get().tarifHoraire()));
        boutonSortirSelection.setDisable(false);
        plan.surlignerPlaque(plaque);
    }

    private void effacerSelection() {
        plaqueSelectionnee = null;
        detailPlaque.setText("Cliquez sur une voiture garée");
        detailArrivee.setText("");
        detailAbonne.setText("");
        detailCout.setText("");
        boutonSortirSelection.setDisable(true);
    }

    private void rechercherPlaque(String saisie) {
        if (saisie == null || saisie.isBlank()) {
            annoncer("Saisissez une plaque à rechercher.");
            return;
        }
        String plaque = saisie.trim().toUpperCase();
        Optional<Parking.EtatPlace> place = parking.rechercherParPlaque(plaque);
        if (place.isPresent()) {
            annoncer("🔍 " + plaque + " est garé place " + place.get().id()
                    + " (" + place.get().type().getLibelle() + ")");
            plan.surlignerPlaque(plaque);
            selectionnerVoiture(plaque);
        } else {
            annoncer("🔍 Aucun véhicule avec la plaque " + plaque + " n'est stationné.");
        }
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
        graphe.getData().add(serieOccupation);

        Label bilan = new Label(String.format(Locale.FRANCE,
                "%s : %d entrées, %d sorties, %d refus, revenus %.2f €",
                parking.getNom(), parking.getTotalEntrees(), parking.getTotalSorties(),
                parking.getTotalRefus(), parking.getRevenusTotaux()));
        bilan.getStyleClass().add("etiquette-statut");
        bilan.setWrapText(true);

        VBox contenu = new VBox(12, graphe, bilan);
        contenu.setPadding(new Insets(16));

        Scene scene = new Scene(contenu, 640, 500);
        scene.getStylesheets().add(feuilleDeStyle());
        fenetre.setScene(scene);
        fenetre.setOnCloseRequest(e -> graphe.getData().clear());
        fenetre.show();
    }

    private void annoncer(String message) {
        Platform.runLater(() -> {
            statut.setText(message);
            journal.getItems().add(0, "[" + LocalTime.now().format(FORMAT_HEURE) + "] " + message);
            if (journal.getItems().size() > 100) {
                journal.getItems().remove(journal.getItems().size() - 1);
            }
        });
    }

    /** Succès rétribués par palier ; appelé après chaque événement marquant. */
    private void verifierSucces() {
        if (parking.getRevenusTotaux() >= 1000) {
            debloquerSucces("1 000 € encaissés");
        }
        if (arriveesSansRefus.get() >= 10) {
            debloquerSucces("Zéro refus sur 10 véhicules");
        }
    }

    private void debloquerSucces(String nom) {
        if (!succesDebloques.add(nom)) {
            return;
        }
        Platform.runLater(() -> {
            listeSucces.setText(String.join("\n",
                    succesDebloques.stream().map(s -> "🏆 " + s).toList()));
            plan.texteFlottantCentre("🏆 " + nom, javafx.scene.paint.Color.web("#FFD700"));
        });
        annoncer("🏆 Succès débloqué : " + nom + " !");
    }

    /** Anime l'incrément de la caisse jusqu'au montant cible. */
    private void animerCaisse(double cible) {
        javafx.animation.Timeline montee = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(Duration.millis(500),
                        new javafx.animation.KeyValue(caisseAffichee, cible,
                                javafx.animation.Interpolator.EASE_OUT)));
        montee.play();
    }

    private void rafraichirCompteurs() {
        Runnable maj = () -> {
            double taux = parking.getTauxOccupation();
            occupation.setText(Math.round(taux * 100) + " %  ·  "
                    + parking.getNbrPlacesLibres() + " libres");
            animerCaisse(parking.getRevenusTotaux());
            palier.setText(taux >= 1.0 ? "🔥 100 % PLEIN !"
                    : taux >= 0.75 ? "⚠ 75 % SURCHAUFFE"
                    : taux >= 0.5 ? "PALIER 50 %"
                    : taux >= 0.25 ? "PALIER 25 %" : "");
            palier.setStyle("-fx-text-fill: " + (taux >= 0.75 ? "#EF4444"
                    : taux >= 0.5 ? "#F59E0B" : "#10B981") + "; -fx-font-weight: bold;");
            kpiRefus.setText(String.valueOf(parking.getTotalRefus()));
            kpiActifs.setText(String.valueOf(plan.nombreDeVoituresVisibles()));

            // Jauge de saturation : vert -> ambre -> rouge
            barreSaturation.setWidth(fondSaturation.getWidth() * taux);
            barreSaturation.setFill(javafx.scene.paint.Color.web(
                    taux >= 0.75 ? "#EF4444" : taux >= 0.5 ? "#F59E0B" : "#10B981"));

            plan.rafraichirLeds();
            serieOccupation.getData().add(new XYChart.Data<>(
                    LocalTime.now().format(FORMAT_HEURE), taux * 100));
            if (serieOccupation.getData().size() > 60) {
                serieOccupation.getData().remove(0);
            }
        };
        if (Platform.isFxApplicationThread()) {
            maj.run();
        } else {
            Platform.runLater(maj);
        }
    }
}
