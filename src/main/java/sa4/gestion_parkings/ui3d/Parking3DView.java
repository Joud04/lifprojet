package sa4.gestion_parkings.ui3d;

import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.Stage;
import javafx.util.Duration;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.ResultatEntree;
import sa4.gestion_parkings.core.Ticket;
import sa4.gestion_parkings.core.TypePlace;
import sa4.gestion_parkings.core.Vehicule;
import sa4.gestion_parkings.core.negotiation.NegociationStandard;
import sa4.gestion_parkings.core.pricing.Tarification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * « Parking Command 3D » : viewport 3D natif JavaFX (48 places, 3 bandes de
 * 2 rangées sur 8 colonnes) connecté au moteur métier {@code core} —
 * allocation {@code PlusProcheStrategy}, négociation {@code NegociationStandard}
 * et règles {@code Tarification} (nuit, abonné, saturation, surge).
 *
 * <p>Le HUD glassmorphism expose télémétrie temps réel, sélecteur de caméras
 * (orbite, isométrique, poursuite, pilote), cycle jour/nuit, super-pouvoirs
 * avec cooldowns et un inspecteur de véhicule interactif.</p>
 */
public class Parking3DView {

    // ---- Topologie (unités scène) ----
    private static final int RANGEES = 6;
    private static final int COLONNES = 8;
    private static final double PAS_COLONNE = 3.2;
    private static final double[] Z_RANGEE = {-12, -8, -2, 2, 8, 12};
    private static final double[] Z_ALLEE = {-15, -5, -5, 5, 5, 15};
    private static final double X_CORRIDOR_ENTREE = 13.5;
    private static final double X_CORRIDOR_SORTIE = -13.5;
    private static final double Z_SPAWN = 24;
    private static final double Z_STOP_ENTREE = 18.8;
    private static final double Z_STOP_SORTIE = 16.4;
    private static final double VITESSE = 7.0;

    private final Parking parking;
    private final Tarification tarification;
    private final Random alea = new Random();

    // ---- Scène 3D ----
    private final Group monde = new Group();
    private final Group voitures = new Group();
    private final List<Place3D> places3d = new ArrayList<>();
    private final Barriere3D barriereEntree = new Barriere3D(X_CORRIDOR_ENTREE - 1.35, 17.5, 0);
    private final Barriere3D barriereSortie = new Barriere3D(X_CORRIDOR_SORTIE - 1.35, 17.5, 0);
    private final List<Node> luminaires = new ArrayList<>();
    private SubScene sousScene;
    private final AmbientLight ambiance = new AmbientLight(Color.rgb(62, 72, 96));
    private final PointLight projecteurCentral = new PointLight(Color.rgb(120, 140, 190));
    private final PointLight projecteurEntree = new PointLight(Color.rgb(90, 190, 210));

    // ---- Caméra ----
    private enum ModeCamera { ORBITE, ISO, POURSUITE, PILOTE }
    private ModeCamera modeCamera = ModeCamera.ORBITE;
    private final Rotate camLacet = new Rotate(-22, Rotate.Y_AXIS);
    private final Rotate camTangage = new Rotate(40, Rotate.X_AXIS);
    private final Translate camPosition = new Translate(0, -1.5, 0);
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private double camDistance = 52;
    private double sourisX;
    private double sourisY;
    private Voiture3D cibleCamera;

    // ---- État de jeu ----
    private final Map<String, Voiture3D> voituresParPlaque = new HashMap<>();
    private final Set<String> plaquesEnSortie = new HashSet<>();
    private final Deque<Runnable> fileEntree = new ArrayDeque<>();
    private boolean barriereEntreeOccupee;
    private boolean enPause;
    private boolean modeNuit = true;
    private double bonusServices;
    private double recettesAffichees;
    private long dernierPaiementNanos;
    private final Set<String> succesDebloques = new HashSet<>();
    private Timeline trafic;

    // ---- HUD ----
    private final Arc jaugeOccupation = new Arc(0, 0, 26, 26, 90, 0);
    private final Label pctOccupation = new Label("0 %");
    private final Label tickerRecettes = new Label("0,00 €");
    private final Label compteurRefus = new Label("0");
    private final Label compteurActifs = new Label("0");
    private final Label statut = new Label("Parking Command 3D en ligne — cliquez un véhicule pour l'inspecter");
    private final Pane calqueParticules = new Pane();
    private HBox barreHud;

    // ---- Inspecteur ----
    private final VBox inspecteur = new VBox(8);
    private final Label inspPlaque = new Label();
    private final Label inspModele = new Label();
    private final Label inspAbonne = new Label();
    private final Label inspEntree = new Label();
    private final Label inspFacture = new Label();
    private final ProgressBar inspBatterie = new ProgressBar(0);
    private final Label inspBatterieLbl = new Label("BATTERIE EV");
    private String plaqueInspectee;

    public Parking3DView() {
        this.tarification = new Tarification(10.0);
        this.parking = Parking.creerParDefaut("Parking Command 3D", RANGEES, COLONNES,
                new NegociationStandard(), tarification);
    }

    public Parking getParking() {
        return parking;
    }

    // ------------------------------------------------------------------
    // Assemblage de l'écran
    // ------------------------------------------------------------------

    public void afficher(Stage stage, Runnable retourAccueil) {
        construireMonde();

        sousScene = new SubScene(monde, 1280, 800, true, SceneAntialiasing.BALANCED);
        sousScene.setFill(Materiaux.OBSIDIENNE);
        camera.setNearClip(0.1);
        camera.setFarClip(400);
        camera.setTranslateZ(-camDistance);
        Group rig = new Group(camera);
        rig.getTransforms().addAll(camPosition, camLacet, camTangage);
        monde.getChildren().add(rig);
        sousScene.setCamera(camera);
        installerControlesSouris();

        calqueParticules.setMouseTransparent(true);

        BorderPane ui = new BorderPane();
        ui.setPickOnBounds(false);
        ui.setTop(construireBarreSuperieure(retourAccueil));
        ui.setRight(inspecteurPane());
        ui.setBottom(construireCommandDeck());

        StackPane racine = new StackPane(sousScene, calqueParticules, ui);
        sousScene.widthProperty().bind(racine.widthProperty());
        sousScene.heightProperty().bind(racine.heightProperty());

        stage.getScene().setRoot(racine);
        racine.getStylesheets().add(feuilleDeStyle());

        appliquerAmbiance();
        demarrerBoucleDeJeu();
        demarrerTrafic();
        rafraichirHud();
    }

    private static String feuilleDeStyle() {
        return Parking3DView.class.getResource("/styles/theme.css").toExternalForm();
    }

    // ------------------------------------------------------------------
    // Construction de l'environnement 3D
    // ------------------------------------------------------------------

    private void construireMonde() {
        monde.getChildren().clear();
        places3d.clear();

        // Sol asphalté humide
        Box sol = new Box(42, 0.1, 50);
        sol.setMaterial(Materiaux.brillant(Color.web("#10151F"), Color.web("#3A4A66")));
        sol.setTranslateY(0.05);
        sol.setTranslateZ(2);
        monde.getChildren().add(sol);

        // Flaques réfléchissantes sur les allées
        double[][] flaques = {{-9, -5, 2.1}, {6, 5, 1.6}, {-3, 15, 2.4}, {10, -15, 1.4},
                {0, -5, 1.2}, {-11, 5, 1.8}, {13.5, 10, 1.5}, {-13.5, -2, 1.3}};
        for (double[] f : flaques) {
            Cylinder flaque = new Cylinder(f[2], 0.02);
            flaque.setMaterial(Materiaux.brillant(Color.web("#0C1220"), Color.web("#9FB8E8")));
            flaque.setOpacity(0.65);
            flaque.setTranslateX(f[0]);
            flaque.setTranslateY(-0.02);
            flaque.setTranslateZ(f[1]);
            monde.getChildren().add(flaque);
        }

        // Places : 3 bandes x 2 rangées x 8 colonnes, pucks côté allée
        List<Parking.EtatPlace> etats = parking.etatDesPlaces();
        for (Parking.EtatPlace etat : etats) {
            double x = (etat.colonne() - (COLONNES - 1) / 2.0) * PAS_COLONNE;
            double z = Z_RANGEE[etat.rangee()];
            double zPuck = Math.signum(Z_ALLEE[etat.rangee()] - z) * (Place3D.LONGUEUR / 2 + 0.35);
            Place3D place = new Place3D(etat.type(), x, z, zPuck);
            places3d.add(place);
            monde.getChildren().add(place);
        }

        // Piliers + poutres structurales + luminaires
        for (double x : new double[]{-14.2, 14.2}) {
            for (double z : new double[]{-12, -4, 4, 12}) {
                Box pilier = new Box(0.6, 5.2, 0.6);
                pilier.setMaterial(Materiaux.mat(Materiaux.GUNMETAL));
                pilier.setTranslateX(x);
                pilier.setTranslateY(-2.6);
                pilier.setTranslateZ(z);
                monde.getChildren().add(pilier);
            }
        }
        for (double z : new double[]{-10, 0, 10}) {
            Box poutre = new Box(29, 0.5, 0.7);
            poutre.setMaterial(Materiaux.mat(Materiaux.GUNMETAL.deriveColor(0, 1, 0.8, 1)));
            poutre.setTranslateY(-5.2);
            poutre.setTranslateZ(z);
            monde.getChildren().add(poutre);
            for (double x : new double[]{-8, 0, 8}) {
                Box luminaire = new Box(2.4, 0.08, 0.3);
                luminaire.setMaterial(Materiaux.emissif(Color.web("#DCE9FF")));
                luminaire.setTranslateX(x);
                luminaire.setTranslateY(-4.9);
                luminaire.setTranslateZ(z);
                luminaires.add(luminaire);
                monde.getChildren().add(luminaire);
            }
        }

        // Cage d'ascenseur vitrée (angle nord-ouest)
        Box cadreAscenseur = new Box(3.2, 5.2, 3.2);
        cadreAscenseur.setMaterial(Materiaux.mat(Materiaux.GUNMETAL));
        cadreAscenseur.setTranslateX(-17.5);
        cadreAscenseur.setTranslateY(-2.6);
        cadreAscenseur.setTranslateZ(-16);
        Box vitrage = new Box(2.9, 4.6, 2.9);
        vitrage.setMaterial(Materiaux.brillant(Color.web("#12314A", 0.4), Color.web("#7FE9FF")));
        vitrage.setOpacity(0.4);
        vitrage.setTranslateX(-17.5);
        vitrage.setTranslateY(-2.7);
        vitrage.setTranslateZ(-16);
        Box cabine = new Box(2.4, 2.2, 2.4);
        cabine.setMaterial(Materiaux.emissif(Color.web("#1B3B55")));
        cabine.setTranslateX(-17.5);
        cabine.setTranslateY(-1.2);
        cabine.setTranslateZ(-16);
        monde.getChildren().addAll(cadreAscenseur, vitrage, cabine);
        TranslateTransition navette = new TranslateTransition(Duration.seconds(6), cabine);
        navette.setToY(-3.6);
        navette.setAutoReverse(true);
        navette.setCycleCount(Animation.INDEFINITE);
        navette.play();

        // Barrières entrée / sortie
        monde.getChildren().addAll(barriereEntree, barriereSortie);

        // Lumières
        projecteurCentral.setTranslateX(0);
        projecteurCentral.setTranslateY(-9);
        projecteurCentral.setTranslateZ(0);
        projecteurEntree.setTranslateX(X_CORRIDOR_ENTREE);
        projecteurEntree.setTranslateY(-7);
        projecteurEntree.setTranslateZ(16);
        monde.getChildren().addAll(ambiance, projecteurCentral, projecteurEntree, voitures);
    }

    // ------------------------------------------------------------------
    // Caméras
    // ------------------------------------------------------------------

    private void installerControlesSouris() {
        sousScene.setOnMousePressed(e -> {
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        sousScene.setOnMouseDragged(e -> {
            if (modeCamera != ModeCamera.ORBITE) {
                return;
            }
            camLacet.setAngle(camLacet.getAngle() - (e.getSceneX() - sourisX) * 0.25);
            camTangage.setAngle(clamp(camTangage.getAngle() + (e.getSceneY() - sourisY) * 0.2, 12, 82));
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        sousScene.setOnScroll(e -> {
            if (modeCamera == ModeCamera.ORBITE || modeCamera == ModeCamera.ISO) {
                camDistance = clamp(camDistance - e.getDeltaY() * 0.05, 16, 95);
                camera.setTranslateZ(-camDistance);
            }
        });
    }

    private void changerCamera(ModeCamera mode) {
        modeCamera = mode;
        switch (mode) {
            case ORBITE -> {
                camPosition.setX(0);
                camPosition.setY(-1.5);
                camPosition.setZ(0);
                camLacet.setAngle(-22);
                camTangage.setAngle(40);
                camDistance = 52;
            }
            case ISO -> {
                camPosition.setX(0);
                camPosition.setY(-1.5);
                camPosition.setZ(0);
                camLacet.setAngle(45);
                camTangage.setAngle(35);
                camDistance = 58;
            }
            case POURSUITE, PILOTE -> {
                if (cibleCamera == null) {
                    cibleCamera = voituresParPlaque.values().stream().findFirst().orElse(null);
                }
            }
        }
        camera.setTranslateZ(-camDistance);
        statut.setText("Caméra " + switch (mode) {
            case ORBITE -> "ORBITE — glisser pour tourner, molette pour zoomer";
            case ISO -> "ISOMÉTRIQUE";
            case POURSUITE -> "POURSUITE — suit le dernier véhicule actif";
            case PILOTE -> "PILOTE — vue subjective embarquée";
        });
    }

    private void suivreCible() {
        if (cibleCamera == null || cibleCamera.getParent() == null) {
            cibleCamera = voituresParPlaque.values().stream().findFirst().orElse(null);
            if (cibleCamera == null) {
                return;
            }
        }
        camPosition.setX(cibleCamera.getTranslateX());
        camPosition.setZ(cibleCamera.getTranslateZ());
        if (modeCamera == ModeCamera.POURSUITE) {
            camPosition.setY(-1.5);
            camLacet.setAngle(cibleCamera.getCap().getAngle() + 180);
            camTangage.setAngle(18);
            camera.setTranslateZ(-13);
        } else {
            camPosition.setY(-1.6);
            camLacet.setAngle(cibleCamera.getCap().getAngle() + 180);
            camTangage.setAngle(6);
            camera.setTranslateZ(-1.2);
        }
    }

    // ------------------------------------------------------------------
    // HUD supérieur
    // ------------------------------------------------------------------

    private VBox construireBarreSuperieure(Runnable retourAccueil) {
        Button retour = new Button("⟵  Hub");
        retour.setOnAction(e -> {
            arreter();
            retourAccueil.run();
        });

        Label titre = new Label("PARKING COMMAND 3D");
        titre.getStyleClass().add("hud3d-titre");

        // Jauge circulaire d'occupation
        Arc fondJauge = new Arc(0, 0, 26, 26, 0, 360);
        fondJauge.setType(ArcType.OPEN);
        fondJauge.setFill(Color.TRANSPARENT);
        fondJauge.setStroke(Color.web("#22304A"));
        fondJauge.setStrokeWidth(6);
        jaugeOccupation.setType(ArcType.OPEN);
        jaugeOccupation.setFill(Color.TRANSPARENT);
        jaugeOccupation.setStroke(Materiaux.NEON_CYAN);
        jaugeOccupation.setStrokeWidth(6);
        pctOccupation.getStyleClass().add("mono3d");
        StackPane jauge = new StackPane(new Group(fondJauge, jaugeOccupation), pctOccupation);
        jauge.setMinSize(64, 64);

        tickerRecettes.getStyleClass().addAll("mono3d", "ticker-recettes");
        compteurRefus.getStyleClass().addAll("mono3d", "compteur-rouge");
        compteurActifs.getStyleClass().addAll("mono3d", "compteur-cyan");

        // Sélecteur de caméras
        ToggleGroup groupeCam = new ToggleGroup();
        HBox cams = new HBox(6);
        for (ModeCamera mode : ModeCamera.values()) {
            ToggleButton bouton = new ToggleButton(switch (mode) {
                case ORBITE -> "ORBITE";
                case ISO -> "ISO";
                case POURSUITE -> "POURSUITE";
                case PILOTE -> "PILOTE";
            });
            bouton.getStyleClass().add("bouton-camera");
            bouton.setToggleGroup(groupeCam);
            bouton.setSelected(mode == ModeCamera.ORBITE);
            bouton.setOnAction(e -> changerCamera(mode));
            cams.getChildren().add(bouton);
        }

        ToggleButton jourNuit = new ToggleButton("☾ NUIT");
        jourNuit.getStyleClass().add("bouton-camera");
        jourNuit.setSelected(true);
        jourNuit.setOnAction(e -> {
            modeNuit = jourNuit.isSelected();
            jourNuit.setText(modeNuit ? "☾ NUIT" : "☀ JOUR");
            appliquerAmbiance();
        });

        barreHud = new HBox(18, retour, titre, jauge,
                bloc("RECETTES", tickerRecettes, null),
                bloc("REFUS", compteurRefus, null),
                bloc("ACTIFS", compteurActifs, null),
                espace(), cams, jourNuit);
        barreHud.setAlignment(Pos.CENTER_LEFT);
        barreHud.getStyleClass().add("hud3d");

        VBox haut = new VBox(barreHud);
        haut.setPadding(new Insets(12, 12, 0, 12));
        haut.setPickOnBounds(false);
        return haut;
    }

    private VBox bloc(String libelle, Label valeur, String unite) {
        Label lib = new Label(libelle + (unite == null ? "" : " " + unite));
        lib.getStyleClass().add("hud3d-libelle");
        VBox boite = new VBox(1, valeur, lib);
        boite.setAlignment(Pos.CENTER_LEFT);
        return boite;
    }

    private Region espace() {
        Region r = new Region();
        HBox.setHgrow(r, javafx.scene.layout.Priority.ALWAYS);
        return r;
    }

    // ------------------------------------------------------------------
    // Command deck & super-pouvoirs
    // ------------------------------------------------------------------

    private VBox construireCommandDeck() {
        Button pause = new Button("⏸ PAUSE");
        pause.getStyleClass().add("bouton-deck");
        pause.setOnAction(e -> {
            enPause = !enPause;
            pause.setText(enPause ? "▶ REPRISE" : "⏸ PAUSE");
            statut.setText(enPause ? "Simulation en pause — les super-pouvoirs restent actifs"
                    : "Simulation relancée");
        });

        Button arrivee = new Button("+ ARRIVÉE");
        arrivee.getStyleClass().add("bouton-deck");
        arrivee.setOnAction(e -> jouerArrivee(vehiculeAleatoire()));

        Button rush = pouvoir("⚡ HEURE DE POINTE", 18, this::heureDePointe);
        Button limo = pouvoir("★ LIMOUSINE VIP", 12, this::limousineVip);
        Button surge = pouvoir("€ SURGE ×2", 30, this::surgePricing);
        Button evacuation = pouvoir("⚠ ÉVACUATION", 25, this::evacuation);

        HBox deck = new HBox(10, pause, arrivee, rush, limo, surge, evacuation);
        deck.setAlignment(Pos.CENTER);
        deck.getStyleClass().add("hud3d");

        statut.getStyleClass().add("hud3d-libelle");
        HBox ligneStatut = new HBox(statut);
        ligneStatut.setAlignment(Pos.CENTER);

        VBox bas = new VBox(8, deck, ligneStatut);
        bas.setPadding(new Insets(0, 12, 12, 12));
        bas.setPickOnBounds(false);
        return bas;
    }

    /** Bouton de super-pouvoir avec cooldown affiché seconde par seconde. */
    private Button pouvoir(String libelle, int cooldownSec, Runnable action) {
        Button bouton = new Button(libelle);
        bouton.getStyleClass().add("bouton-deck");
        bouton.setOnAction(e -> {
            action.run();
            bouton.setDisable(true);
            Timeline compte = new Timeline();
            for (int s = 0; s <= cooldownSec; s++) {
                int restant = cooldownSec - s;
                compte.getKeyFrames().add(new KeyFrame(Duration.seconds(s),
                        ev -> bouton.setText(restant > 0 ? libelle + " (" + restant + ")" : libelle)));
            }
            compte.setOnFinished(ev -> bouton.setDisable(false));
            compte.play();
        });
        return bouton;
    }

    private void heureDePointe() {
        statut.setText("⚡ Heure de pointe : rafale de 6 véhicules !");
        long refusAvant = parking.getTotalRefus();
        for (int i = 0; i < 6; i++) {
            PauseTransition delai = new PauseTransition(Duration.millis(650 * i));
            delai.setOnFinished(e -> jouerArrivee(vehiculeAleatoire()));
            delai.play();
        }
        PauseTransition verdict = new PauseTransition(Duration.seconds(14));
        verdict.setOnFinished(e -> {
            if (parking.getTotalRefus() == refusAvant) {
                debloquerSucces("Rush Maîtrisé");
            }
        });
        verdict.play();
    }

    private void limousineVip() {
        String plaque = "LIMO" + (100 + alea.nextInt(900));
        double offre = tarification.getTarifHoraireBase() * 1.8 + alea.nextInt(8);
        statut.setText("★ Limousine " + plaque + " en approche — client premium ×1.8");
        jouerArrivee(new Vehicule(plaque, false, offre, TypePlace.VIP));
    }

    private void surgePricing() {
        tarification.setMultiplicateurExceptionnel(2.0);
        barreHud.getStyleClass().add("hud-surge3d");
        statut.setText("€ SURGE PRICING ×2 actif pendant 20 s — tarifs d'entrée doublés !");
        particule("SURGE ×2 ACTIVÉ", Materiaux.AMBRE);
        PauseTransition fin = new PauseTransition(Duration.seconds(20));
        fin.setOnFinished(e -> {
            tarification.setMultiplicateurExceptionnel(1.0);
            barreHud.getStyleClass().remove("hud-surge3d");
            statut.setText("Surge pricing terminé — tarification nominale rétablie");
        });
        fin.play();
    }

    private void evacuation() {
        List<String> plaques = new ArrayList<>(voituresParPlaque.keySet());
        plaques.removeAll(plaquesEnSortie);
        statut.setText("⚠ Évacuation générale : " + plaques.size() + " véhicules facturés en sortie");
        int i = 0;
        for (String plaque : plaques) {
            PauseTransition delai = new PauseTransition(Duration.millis(450 * i++));
            delai.setOnFinished(e -> jouerSortie(plaque));
            delai.play();
        }
    }

    // ------------------------------------------------------------------
    // Inspecteur de véhicule
    // ------------------------------------------------------------------

    private VBox inspecteurPane() {
        Label titre = new Label("INSPECTEUR VÉHICULE");
        titre.getStyleClass().add("hud3d-titre");
        inspPlaque.getStyleClass().addAll("mono3d", "ticker-recettes");
        inspModele.getStyleClass().add("hud3d-libelle");
        inspAbonne.getStyleClass().add("hud3d-libelle");
        inspEntree.getStyleClass().addAll("mono3d", "compteur-cyan");
        inspFacture.getStyleClass().addAll("mono3d", "ticker-recettes");
        inspBatterie.setPrefWidth(180);
        inspBatterieLbl.getStyleClass().add("hud3d-libelle");

        Button sortirFacturer = new Button("Sortir & Facturer");
        sortirFacturer.getStyleClass().add("bouton-deck");
        sortirFacturer.setMaxWidth(Double.MAX_VALUE);
        sortirFacturer.setOnAction(e -> {
            if (plaqueInspectee != null) {
                jouerSortie(plaqueInspectee);
                fermerInspecteur();
            }
        });
        Button deplacer = new Button("Déplacer");
        deplacer.getStyleClass().add("bouton-deck");
        deplacer.setMaxWidth(Double.MAX_VALUE);
        deplacer.setOnAction(e -> {
            if (plaqueInspectee != null) {
                manoeuvreDeplacement(plaqueInspectee);
            }
        });
        Button lavage = new Button("Lavage express (+8 €)");
        lavage.getStyleClass().add("bouton-deck");
        lavage.setMaxWidth(Double.MAX_VALUE);
        lavage.setOnAction(e -> {
            bonusServices += 8.0;
            particule("+8,00 € LAVAGE", Materiaux.EMERAUDE);
            statut.setText("🧽 Lavage express facturé sur " + plaqueInspectee);
            verifierSucces();
        });
        Button fermerBtn = new Button("Fermer");
        fermerBtn.setMaxWidth(Double.MAX_VALUE);
        fermerBtn.setOnAction(e -> fermerInspecteur());

        inspecteur.getChildren().addAll(titre, inspPlaque, inspModele, inspAbonne, inspEntree,
                inspBatterieLbl, inspBatterie, inspFacture,
                sortirFacturer, deplacer, lavage, fermerBtn);
        inspecteur.getStyleClass().add("hud3d");
        inspecteur.setMaxHeight(Region.USE_PREF_SIZE);
        inspecteur.setVisible(false);
        inspecteur.managedProperty().bind(inspecteur.visibleProperty());
        BorderPane.setMargin(inspecteur, new Insets(12));
        inspecteur.setPickOnBounds(false);
        return inspecteur;
    }

    private void inspecter(String plaque) {
        Optional<Ticket> ticket = parking.ticketDe(plaque);
        if (ticket.isEmpty()) {
            return;
        }
        plaqueInspectee = plaque;
        Voiture3D voiture = voituresParPlaque.get(plaque);
        inspPlaque.setText(plaque);
        inspModele.setText("Modèle : " + switch (voiture.getModele()) {
            case BERLINE -> "Berline";
            case SUV_ELECTRIQUE -> "SUV électrique";
            case VAN -> "Van utilitaire";
            case SUPERCAR_VIP -> "Supercar VIP";
        });
        inspAbonne.setText(plaque.startsWith("LIMO") ? "Client premium ×1.8" : "Visiteur");
        inspEntree.setText("Entrée " + ticket.get().heureEntree()
                .format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        boolean ev = voiture.getModele() == Voiture3D.Modele.SUV_ELECTRIQUE;
        inspBatterie.setVisible(ev);
        inspBatterie.setManaged(ev);
        inspBatterieLbl.setVisible(ev);
        inspBatterieLbl.setManaged(ev);
        majFactureInspecteur();
        inspecteur.setVisible(true);
        cibleCamera = voiture;
    }

    private void majFactureInspecteur() {
        if (plaqueInspectee == null) {
            return;
        }
        parking.ticketDe(plaqueInspectee).ifPresent(t -> {
            double montant = tarification.montantDu(t.tarifHoraire(), t.heureEntree(),
                    LocalDateTime.now());
            inspFacture.setText(String.format(Locale.FRANCE, "Facture courante : %.2f €", montant));
            long secondes = java.time.Duration.between(t.heureEntree(), LocalDateTime.now()).toSeconds();
            inspBatterie.setProgress(Math.min(1.0, 0.15 + secondes / 90.0));
        });
    }

    private void fermerInspecteur() {
        plaqueInspectee = null;
        inspecteur.setVisible(false);
    }

    // ------------------------------------------------------------------
    // Boucle de jeu (AnimationTimer) & ambiance
    // ------------------------------------------------------------------

    private AnimationTimer boucle;

    private void demarrerBoucleDeJeu() {
        boucle = new AnimationTimer() {
            private long dernierInspecteur;

            @Override
            public void handle(long maintenant) {
                double phase = (maintenant % 1_400_000_000L) / 1_400_000_000.0;
                double intensite = 0.5 + 0.5 * Math.sin(phase * Math.PI * 2);
                for (Place3D place : places3d) {
                    place.pulser(intensite);
                }

                // Ticker de recettes lissé
                double cible = parking.getRevenusTotaux() + bonusServices;
                recettesAffichees += (cible - recettesAffichees) * 0.08;
                tickerRecettes.setText(String.format(Locale.FRANCE, "%.2f €", recettesAffichees));

                if (modeCamera == ModeCamera.POURSUITE || modeCamera == ModeCamera.PILOTE) {
                    suivreCible();
                }
                if (maintenant - dernierInspecteur > 500_000_000L) {
                    dernierInspecteur = maintenant;
                    majFactureInspecteur();
                }
            }
        };
        boucle.start();
    }

    private void appliquerAmbiance() {
        if (modeNuit) {
            sousScene.setFill(Materiaux.OBSIDIENNE);
            ambiance.setColor(Color.rgb(62, 72, 96));
            projecteurCentral.setColor(Color.rgb(120, 140, 190));
            projecteurEntree.setColor(Color.rgb(90, 190, 210));
        } else {
            sousScene.setFill(Color.web("#46566E"));
            ambiance.setColor(Color.rgb(190, 198, 212));
            projecteurCentral.setColor(Color.rgb(230, 235, 245));
            projecteurEntree.setColor(Color.rgb(200, 220, 230));
        }
        for (Node luminaire : luminaires) {
            luminaire.setOpacity(modeNuit ? 1.0 : 0.25);
        }
        for (Voiture3D voiture : voituresParPlaque.values()) {
            voiture.allumerPhares(false);
        }
    }

    private void demarrerTrafic() {
        trafic = new Timeline(new KeyFrame(Duration.seconds(3.6), e -> {
            if (!enPause && alea.nextDouble() < 0.7) {
                jouerArrivee(vehiculeAleatoire());
            }
        }));
        trafic.setCycleCount(Animation.INDEFINITE);
        trafic.play();
    }

    private void arreter() {
        if (boucle != null) {
            boucle.stop();
        }
        if (trafic != null) {
            trafic.stop();
        }
    }

    private Vehicule vehiculeAleatoire() {
        String plaque = "" + (char) ('A' + alea.nextInt(26)) + (char) ('A' + alea.nextInt(26))
                + (100 + alea.nextInt(900)) + (char) ('A' + alea.nextInt(26)) + (char) ('A' + alea.nextInt(26));
        boolean abonne = alea.nextDouble() < 0.3;
        double offre = 6 + alea.nextDouble() * 9;
        TypePlace besoin = switch (alea.nextInt(10)) {
            case 0 -> TypePlace.ELECTRIQUE;
            case 1 -> TypePlace.HANDICAPE;
            case 2 -> TypePlace.VIP;
            default -> TypePlace.STANDARD;
        };
        return new Vehicule(plaque, abonne, offre, besoin);
    }

    // ------------------------------------------------------------------
    // Chorégraphies d'arrivée / sortie
    // ------------------------------------------------------------------

    private void jouerArrivee(Vehicule vehicule) {
        Voiture3D.Modele modele;
        if (vehicule.getImmatriculation().startsWith("LIMO")) {
            modele = Voiture3D.Modele.SUPERCAR_VIP;
        } else if (vehicule.getBesoinPlace() == TypePlace.ELECTRIQUE) {
            modele = Voiture3D.Modele.SUV_ELECTRIQUE;
        } else {
            modele = alea.nextInt(4) == 0 ? Voiture3D.Modele.VAN : Voiture3D.Modele.BERLINE;
        }
        Voiture3D voiture = new Voiture3D(vehicule.getImmatriculation(), modele);
        voiture.setTranslateX(X_CORRIDOR_ENTREE);
        voiture.setTranslateZ(Z_SPAWN);
        voiture.getCap().setAngle(180);
        voiture.allumerPhares(modeNuit);
        voiture.setOnMouseClicked(e -> {
            inspecter(voiture.getPlaque());
            e.consume();
        });
        voitures.getChildren().add(voiture);
        cibleCamera = voiture;

        Animation approche = rouler(voiture, true,
                new double[]{X_CORRIDOR_ENTREE, Z_STOP_ENTREE});
        approche.setOnFinished(e -> {
            voiture.freiner(true);
            fileEntree.add(() -> resoudreEntree(voiture, vehicule));
            traiterFileEntree();
        });
        approche.play();
    }

    private void traiterFileEntree() {
        if (barriereEntreeOccupee || fileEntree.isEmpty()) {
            return;
        }
        barriereEntreeOccupee = true;
        fileEntree.poll().run();
    }

    private void resoudreEntree(Voiture3D voiture, Vehicule vehicule) {
        // Temps de négociation simulé devant la barrière
        PauseTransition negociation = new PauseTransition(Duration.millis(700));
        negociation.setOnFinished(e -> {
            ResultatEntree resultat = parking.entrer(vehicule, LocalDateTime.now());
            if (!resultat.estAccepte()) {
                String motif = resultat.statut() == ResultatEntree.Statut.PARKING_PLEIN
                        ? "COMPLET !" : "NÉGOCIATION ÉCHOUÉE !";
                particule(motif, Materiaux.CRAMOISI);
                statut.setText("⛔ " + vehicule.getImmatriculation() + " refusé — " + motif.toLowerCase(Locale.FRANCE));
                rafraichirHud();
                repartirRefuse(voiture);
                return;
            }
            Ticket ticket = resultat.ticket().orElseThrow();
            barriereEntree.ouvrir(() -> {
                voiture.freiner(false);
                Animation trajet = trajetVersPlace(voiture, ticket.idPlace());
                trajet.setOnFinished(fin -> {
                    voiture.clignoter(false);
                    voiture.freiner(false);
                    voiture.allumerPhares(false);
                    rafraichirLeds();
                    rafraichirHud();
                    programmerDepart(ticket.immatriculation());
                });
                trajet.play();
                voituresParPlaque.put(ticket.immatriculation(), voiture);
                statut.setText("✔ " + ticket.immatriculation() + " → place " + ticket.idPlace()
                        + String.format(Locale.FRANCE, " au tarif négocié %.2f €/h", ticket.tarifHoraire()));
                PauseTransition refermer = new PauseTransition(Duration.seconds(1.6));
                refermer.setOnFinished(ev -> {
                    barriereEntree.fermer();
                    barriereEntreeOccupee = false;
                    traiterFileEntree();
                });
                refermer.play();
            });
        });
        negociation.play();
    }

    private void repartirRefuse(Voiture3D voiture) {
        voiture.freiner(false);
        voiture.reculer(true);
        TranslateTransition recul = new TranslateTransition(
                Duration.seconds((Z_SPAWN - Z_STOP_ENTREE) / (VITESSE * 0.55)), voiture);
        recul.setToZ(Z_SPAWN);
        recul.setInterpolator(Interpolator.EASE_IN);
        recul.setOnFinished(e -> retirerVoiture(voiture));
        recul.play();
        barriereEntreeOccupee = false;
        PauseTransition suite = new PauseTransition(Duration.millis(400));
        suite.setOnFinished(e -> traiterFileEntree());
        suite.play();
    }

    private Animation trajetVersPlace(Voiture3D voiture, int idPlace) {
        int rangee = idPlace / COLONNES;
        int colonne = idPlace % COLONNES;
        double xPlace = (colonne - (COLONNES - 1) / 2.0) * PAS_COLONNE;
        double zPlace = Z_RANGEE[rangee];
        double zAllee = Z_ALLEE[rangee];

        // Corridor -> allée de la rangée -> insertion finale (clignotants + freinage)
        return rouler(voiture, true,
                () -> {
                    voiture.clignoter(true);
                    voiture.freiner(true);
                },
                new double[]{X_CORRIDOR_ENTREE, zAllee},
                new double[]{xPlace, zAllee},
                new double[]{xPlace, zPlace});
    }

    private void programmerDepart(String plaque) {
        PauseTransition sejour = new PauseTransition(Duration.seconds(24 + alea.nextInt(28)));
        sejour.setOnFinished(e -> {
            if (enPause) {
                programmerDepart(plaque);
            } else if (voituresParPlaque.containsKey(plaque)) {
                jouerSortie(plaque);
            }
        });
        sejour.play();
    }

    private void jouerSortie(String plaque) {
        Voiture3D voiture = voituresParPlaque.get(plaque);
        if (voiture == null || !plaquesEnSortie.add(plaque)) {
            return;
        }
        Optional<Ticket> ticket = parking.ticketDe(plaque);
        int idPlace = ticket.map(Ticket::idPlace).orElse(0);
        int rangee = idPlace / COLONNES;
        double zAllee = Z_ALLEE[rangee];

        // Facturation au moteur métier dès la libération de la place
        parking.sortir(plaque, LocalDateTime.now()).ifPresent(facture -> {
            boolean vip = plaque.startsWith("LIMO");
            particule(String.format(Locale.FRANCE, "+%.2f €%s", facture.montant(),
                    vip ? " [VIP !]" : ""), vip ? Materiaux.AMBRE : Materiaux.EMERAUDE);
            long maintenant = System.nanoTime();
            if (dernierPaiementNanos > 0 && maintenant - dernierPaiementNanos < 6_000_000_000L) {
                particule("COMBO ×2 !", Materiaux.NEON_CYAN);
            }
            dernierPaiementNanos = maintenant;
            verifierSucces();
        });
        rafraichirLeds();
        rafraichirHud();

        voiture.allumerPhares(modeNuit);
        voiture.reculer(true);
        voiture.freiner(true);
        TranslateTransition recul = new TranslateTransition(
                Duration.seconds(Math.abs(zAllee - voiture.getTranslateZ()) / (VITESSE * 0.5)), voiture);
        recul.setToZ(zAllee);
        recul.setInterpolator(Interpolator.EASE_BOTH);
        recul.setOnFinished(e -> {
            voiture.reculer(false);
            voiture.freiner(false);
            Animation evacuation = rouler(voiture, false,
                    new double[]{X_CORRIDOR_SORTIE, zAllee},
                    new double[]{X_CORRIDOR_SORTIE, Z_STOP_SORTIE});
            evacuation.setOnFinished(fin -> {
                voiture.freiner(true);
                barriereSortie.ouvrir(() -> {
                    voiture.freiner(false);
                    Animation depart = rouler(voiture, false,
                            new double[]{X_CORRIDOR_SORTIE, Z_SPAWN});
                    depart.setOnFinished(dernier -> {
                        retirerVoiture(voiture);
                        plaquesEnSortie.remove(plaque);
                        voituresParPlaque.remove(plaque);
                        barriereSortie.fermer();
                        if (plaque.equals(plaqueInspectee)) {
                            fermerInspecteur();
                        }
                        rafraichirHud();
                    });
                    depart.play();
                });
            });
            evacuation.play();
        });
        recul.play();
    }

    /** Manœuvre « Déplacer » : sortie de place, boucle dans l'allée, ré-insertion. */
    private void manoeuvreDeplacement(String plaque) {
        Voiture3D voiture = voituresParPlaque.get(plaque);
        Optional<Ticket> ticket = parking.ticketDe(plaque);
        if (voiture == null || ticket.isEmpty() || plaquesEnSortie.contains(plaque)) {
            return;
        }
        int idPlace = ticket.get().idPlace();
        int rangee = idPlace / COLONNES;
        double xPlace = voiture.getTranslateX();
        double zPlace = voiture.getTranslateZ();
        double zAllee = Z_ALLEE[rangee];
        double capInitial = voiture.getCap().getAngle();
        statut.setText("↔ Manœuvre de repositionnement de " + plaque);

        voiture.reculer(true);
        TranslateTransition recul = new TranslateTransition(Duration.seconds(1.2), voiture);
        recul.setToZ(zAllee);
        recul.setInterpolator(Interpolator.EASE_BOTH);
        recul.setOnFinished(e -> {
            voiture.reculer(false);
            Animation boucleAllee = rouler(voiture, false,
                    new double[]{xPlace + (xPlace > 0 ? -5.5 : 5.5), zAllee},
                    new double[]{xPlace, zAllee});
            boucleAllee.setOnFinished(fin -> {
                voiture.clignoter(true);
                Animation insertion = rouler(voiture, true, new double[]{xPlace, zPlace});
                insertion.setOnFinished(dernier -> {
                    voiture.clignoter(false);
                    voiture.freiner(false);
                    Timeline capFinal = new Timeline(new KeyFrame(Duration.millis(240),
                            new KeyValue(voiture.getCap().angleProperty(), capInitial,
                                    Interpolator.EASE_BOTH)));
                    capFinal.play();
                });
                insertion.play();
            });
            boucleAllee.play();
        });
        recul.play();
    }

    // ------------------------------------------------------------------
    // Moteur de trajectoire : virages lissés + roulis de caisse
    // ------------------------------------------------------------------

    /**
     * Enchaîne des segments vers les points {@code (x, z)} donnés : rotation
     * de cap lissée avec roulis de caisse dans les virages, translation à
     * vitesse constante, et freinage doux (EASE_OUT) sur le dernier segment
     * si {@code freinageFinal} est vrai.
     */
    private Animation rouler(Voiture3D voiture, boolean freinageFinal, double[]... cibles) {
        return rouler(voiture, freinageFinal, null, cibles);
    }

    private Animation rouler(Voiture3D voiture, boolean freinageFinal,
                             Runnable auDernierSegment, double[]... cibles) {
        SequentialTransition suite = new SequentialTransition();
        double x = voiture.getTranslateX();
        double z = voiture.getTranslateZ();
        double cap = voiture.getCap().getAngle();

        for (int i = 0; i < cibles.length; i++) {
            double dx = cibles[i][0] - x;
            double dz = cibles[i][1] - z;
            double distance = Math.hypot(dx, dz);
            if (distance < 0.05) {
                continue;
            }
            double capCible = Math.toDegrees(Math.atan2(dx, dz));
            double delta = ((capCible - cap + 540) % 360) - 180;
            if (Math.abs(delta) > 1) {
                double roulisMax = clamp(-delta / 9.0, -8, 8);
                Timeline virage = new Timeline(
                        new KeyFrame(Duration.ZERO,
                                new KeyValue(voiture.getRoulis().angleProperty(), 0)),
                        new KeyFrame(Duration.millis(150),
                                new KeyValue(voiture.getRoulis().angleProperty(), roulisMax,
                                        Interpolator.EASE_OUT)),
                        new KeyFrame(Duration.millis(300),
                                new KeyValue(voiture.getCap().angleProperty(), cap + delta,
                                        Interpolator.EASE_BOTH),
                                new KeyValue(voiture.getRoulis().angleProperty(), 0,
                                        Interpolator.EASE_IN)));
                suite.getChildren().add(virage);
                cap += delta;
            }
            boolean dernier = i == cibles.length - 1;
            if (dernier && auDernierSegment != null) {
                suite.getChildren().add(new Timeline(
                        new KeyFrame(Duration.millis(1), e -> auDernierSegment.run())));
            }
            TranslateTransition segment = new TranslateTransition(
                    Duration.seconds(distance / VITESSE * (dernier && freinageFinal ? 1.5 : 1.0)),
                    voiture);
            segment.setToX(cibles[i][0]);
            segment.setToZ(cibles[i][1]);
            segment.setInterpolator(dernier && freinageFinal
                    ? Interpolator.EASE_OUT : Interpolator.LINEAR);
            suite.getChildren().add(segment);
            x = cibles[i][0];
            z = cibles[i][1];
        }
        return suite;
    }

    private void retirerVoiture(Voiture3D voiture) {
        voiture.liberer();
        voitures.getChildren().remove(voiture);
        if (cibleCamera == voiture) {
            cibleCamera = null;
        }
    }

    // ------------------------------------------------------------------
    // Télémétrie, particules & succès
    // ------------------------------------------------------------------

    private void rafraichirLeds() {
        for (Parking.EtatPlace etat : parking.etatDesPlaces()) {
            places3d.get(etat.id()).majEtat(etat.occupee());
        }
    }

    private void rafraichirHud() {
        double taux = parking.getTauxOccupation();
        jaugeOccupation.setLength(-360 * taux);
        Color couleur = taux >= 0.9 ? Materiaux.CRAMOISI
                : taux >= 0.75 ? Materiaux.AMBRE : Materiaux.NEON_CYAN;
        jaugeOccupation.setStroke(couleur);
        pctOccupation.setText(Math.round(taux * 100) + " %");
        pctOccupation.setTextFill(couleur);
        compteurRefus.setText(String.valueOf(parking.getTotalRefus()));
        compteurActifs.setText(String.valueOf(voituresParPlaque.size()));
    }

    /** Particule flottante de récompense (cash, combo, alerte). */
    private void particule(String texte, Color couleur) {
        Label label = new Label(texte);
        label.getStyleClass().add("particule-cash");
        label.setTextFill(couleur);
        double largeur = Math.max(400, calqueParticules.getWidth());
        label.setLayoutX(largeur * (0.3 + alea.nextDouble() * 0.4));
        label.setLayoutY(Math.max(200, calqueParticules.getHeight() * 0.45));
        calqueParticules.getChildren().add(label);

        TranslateTransition montee = new TranslateTransition(Duration.millis(1400), label);
        montee.setByY(-70);
        montee.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fondu = new FadeTransition(Duration.millis(1400), label);
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        ParallelTransition envol = new ParallelTransition(montee, fondu);
        envol.setOnFinished(e -> calqueParticules.getChildren().remove(label));
        envol.play();
    }

    private void verifierSucces() {
        double recettes = parking.getRevenusTotaux() + bonusServices;
        if (recettes > 0) {
            debloquerSucces("Première Caisse");
        }
        if (recettes >= 500) {
            debloquerSucces("Jackpot 500 €");
        }
    }

    private void debloquerSucces(String nom) {
        if (!succesDebloques.add(nom)) {
            return;
        }
        Label toast = new Label("🏆 SUCCÈS DÉBLOQUÉ — " + nom);
        toast.getStyleClass().add("toast-succes");
        double largeur = Math.max(500, calqueParticules.getWidth());
        toast.setLayoutX(largeur / 2 - 160);
        toast.setLayoutY(110);
        calqueParticules.getChildren().add(toast);

        ScaleTransition pop = new ScaleTransition(Duration.millis(260), toast);
        pop.setFromX(0.6);
        pop.setFromY(0.6);
        pop.setToX(1.0);
        pop.setToY(1.0);
        pop.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fondu = new FadeTransition(Duration.millis(600), toast);
        fondu.setDelay(Duration.seconds(2.4));
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        SequentialTransition sequence = new SequentialTransition(pop, fondu);
        sequence.setOnFinished(e -> calqueParticules.getChildren().remove(toast));
        sequence.play();
    }

    private static double clamp(double valeur, double min, double max) {
        return Math.max(min, Math.min(max, valeur));
    }
}
