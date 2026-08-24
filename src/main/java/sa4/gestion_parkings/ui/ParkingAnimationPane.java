package sa4.gestion_parkings.ui;

import javafx.animation.Animation;
import javafx.animation.FillTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;
import sa4.gestion_parkings.core.Parking;
import sa4.gestion_parkings.core.TypePlace;
import sa4.gestion_parkings.core.Vehicule;
import javafx.scene.layout.Pane;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Plan 2D animé du parking : allées asphaltées avec marquages au sol,
 * places typées (♿ / ⚡ / ★), barrières pivotantes avec feu bicolore,
 * et voitures qui roulent, manœuvrent et se garent sur leur place attribuée.
 *
 * <p>Cette classe vit exclusivement sur le fil JavaFX : toutes ses méthodes
 * publiques doivent être appelées via {@code Platform.runLater} depuis les
 * fils de simulation. Le modèle {@link Parking} reste la source de vérité ;
 * ce panneau ne fait qu'illustrer ses décisions.</p>
 */
public class ParkingAnimationPane extends Pane {

    // ---- Géométrie du plan (coordonnées logiques en pixels) ----
    private static final double SLOT_W = 76, SLOT_H = 84, COL_PITCH = 86;
    private static final double AISLE_H = 66, ROW_PITCH = SLOT_H + AISLE_H;
    private static final double X0 = 250, Y0 = 30;
    private static final double ALLEE_X = 170;      // centre de l'allée verticale d'entrée
    private static final double SORTIE_X = 820;     // centre de la voie de sortie
    private static final double DEMI_VOIE = 38;
    private static final double Y_STOP_ENTREE = 685, Y_BARRIERE_ENTREE = 655;
    private static final double Y_STOP_SORTIE = 625, Y_BARRIERE_SORTIE = 655;
    private static final double Y_SPAWN = 770, Y_EVASION = 770;
    private static final double VITESSE_PX_S = 220; // vitesse de croisière des voitures
    private static final double RAYON_VIRAGE = 34;  // rayon des virages incurvés

    private final Parking parking;
    private final int rangees;

    private final Map<String, VoitureSprite> voitures = new HashMap<>();
    private final Map<Integer, Rectangle> rectanglesPlaces = new HashMap<>();
    private final Map<Integer, Circle> leds = new HashMap<>();
    private final List<Rectangle> dallesElectriquesLibres = new ArrayList<>();
    private final List<Circle> etoilesVip = new ArrayList<>();
    private final List<Polygon> fleches = new ArrayList<>();
    private final List<Animation> animationsActives = new ArrayList<>();
    private final List<String> plaquesGarees = new ArrayList<>();

    private final Barriere barriereEntree;
    private final Barriere barriereSortie;
    private final Deque<Runnable> fileEntree = new ArrayDeque<>();
    private final Deque<Runnable> fileSortie = new ArrayDeque<>();
    private boolean entreeOccupee;
    private boolean sortieOccupee;

    private double vitesse = 1.0;
    private Consumer<String> onVoitureCliquee = plaque -> { };

    public ParkingAnimationPane(Parking parking) {
        this.parking = parking;
        this.rangees = 1 + parking.etatDesPlaces().stream()
                .mapToInt(Parking.EtatPlace::rangee).max().orElse(0);

        setPrefSize(880, 700);
        setMinSize(880, 700);
        setMaxSize(880, 700);
        setStyle("-fx-background-color: #0B0F19; -fx-background-radius: 14; "
                + "-fx-border-color: #334155; -fx-border-radius: 14; -fx-border-width: 1;");

        dessinerVoies();
        dessinerPlaces();
        demarrerPulsations();

        barriereEntree = new Barriere(ALLEE_X - DEMI_VOIE, Y_BARRIERE_ENTREE, 2 * DEMI_VOIE);
        barriereSortie = new Barriere(SORTIE_X - DEMI_VOIE, Y_BARRIERE_SORTIE, 2 * DEMI_VOIE);
        getChildren().addAll(barriereEntree, barriereSortie);

        Text entree = etiquetteVoie("ENTRÉE", ALLEE_X - 30, 695);
        Text sortie = etiquetteVoie("SORTIE", SORTIE_X - 28, 695);
        getChildren().addAll(entree, sortie);
    }

    // ------------------------------------------------------------------
    // Décor : voies, marquages, places
    // ------------------------------------------------------------------

    private void dessinerVoies() {
        Color asphalte = Color.web("#151C29");

        // Allée verticale d'entrée et voie de sortie
        getChildren().add(rectangle(ALLEE_X - DEMI_VOIE, 110, 2 * DEMI_VOIE, 620, asphalte));
        getChildren().add(rectangle(SORTIE_X - DEMI_VOIE, 110, 2 * DEMI_VOIE, 620, asphalte));

        // Allées horizontales sous chaque rangée, reliant entrée et sortie
        for (int r = 0; r < rangees; r++) {
            double y = centreAlleeY(r);
            getChildren().add(rectangle(ALLEE_X - DEMI_VOIE, y - 28,
                    SORTIE_X + DEMI_VOIE - (ALLEE_X - DEMI_VOIE), 56, asphalte));
        }

        // Lignes centrales discontinues + flèches directionnelles
        for (int r = 0; r < rangees; r++) {
            double y = centreAlleeY(r);
            Line ligne = new Line(ALLEE_X + DEMI_VOIE, y, SORTIE_X - DEMI_VOIE, y);
            ligne.setStroke(Color.web("#ffffff", 0.35));
            ligne.setStrokeWidth(2);
            ligne.getStrokeDashArray().addAll(14.0, 12.0);
            getChildren().add(ligne);
            // Chevrons néon de circulation vers la droite (animés en vague)
            getChildren().add(fleche(340, y, 90));
            getChildren().add(fleche(500, y, 90));
            getChildren().add(fleche(660, y, 90));
        }
        Line ligneEntree = new Line(ALLEE_X, 130, ALLEE_X, 720);
        ligneEntree.setStroke(Color.web("#ffffff", 0.35));
        ligneEntree.setStrokeWidth(2);
        ligneEntree.getStrokeDashArray().addAll(14.0, 12.0);
        getChildren().add(ligneEntree);
        getChildren().add(fleche(ALLEE_X, 420, 0));   // montée vers les allées
        getChildren().add(fleche(SORTIE_X, 420, 180)); // descente vers la sortie
    }

    private void dessinerPlaces() {
        for (Parking.EtatPlace place : parking.etatDesPlaces()) {
            double x = xPlace(place.colonne());
            double y = yPlace(place.rangee());

            Rectangle sol = new Rectangle(x, y, SLOT_W, SLOT_H);
            sol.setFill(teinteDeFond(place.type()));
            sol.setStroke(couleurMarquage(place.type()));
            sol.setStrokeWidth(2.5);
            sol.setArcWidth(8);
            sol.setArcHeight(8);
            rectanglesPlaces.put(place.id(), sol);

            Text picto = new Text(pictogramme(place.type()));
            picto.setFont(Font.font(22));
            picto.setFill(couleurMarquage(place.type()));
            picto.setOpacity(0.85);
            picto.setX(x + SLOT_W / 2 - 11);
            picto.setY(y + SLOT_H / 2 + 8);

            // Numéro de place peint au sol
            Text numero = new Text(String.format("%02d", place.id()));
            numero.setFont(Font.font("Consolas", 11));
            numero.setFill(Color.web("#ffffff", 0.45));
            numero.setX(x + 6);
            numero.setY(y + 14);

            // Pastille LED d'état (verte libre / rouge occupée, teinte par type)
            Circle led = new Circle(x + SLOT_W - 10, y + 10, 4);
            leds.put(place.id(), led);

            getChildren().addAll(sol, picto, numero, led);

            // Micro-étoiles scintillantes sur les dalles VIP
            if (place.type() == TypePlace.VIP) {
                double[][] positions = {{14, 24}, {SLOT_W - 18, 40}, {20, SLOT_H - 16}};
                for (double[] pos : positions) {
                    Circle etoile = new Circle(x + pos[0], y + pos[1], 1.6, Color.web("#FFE9A0"));
                    etoile.setEffect(new javafx.scene.effect.DropShadow(4, Color.web("#FFD700")));
                    etoilesVip.add(etoile);
                    getChildren().add(etoile);
                }
            }
        }
        rafraichirLeds();
    }

    /**
     * Met à jour LED et dalles rétro-éclairées selon l'état réel du parking :
     * halo vert néon (libre), rouge incandescent (occupée), cyan pulsé
     * (recharge libre), doré (VIP), indigo (PMR).
     */
    public void rafraichirLeds() {
        dallesElectriquesLibres.clear();
        for (Parking.EtatPlace place : parking.etatDesPlaces()) {
            Circle led = leds.get(place.id());
            Rectangle sol = rectanglesPlaces.get(place.id());
            if (led == null || sol == null) {
                continue;
            }
            Color couleur = place.occupee() ? Color.web("#EF4444") : couleurLedLibre(place.type());
            led.setFill(couleur);
            led.setEffect(new javafx.scene.effect.DropShadow(8, couleur));

            // Dalle rétro-éclairée : lueur colorée + fond teinté
            sol.setFill(place.occupee()
                    ? Color.web("#EF4444", 0.16)
                    : teinteDeFond(place.type()));
            javafx.scene.effect.DropShadow lueur = new javafx.scene.effect.DropShadow(
                    place.occupee() ? 10 : 12, couleur);
            lueur.setSpread(0.15);
            sol.setEffect(lueur);

            if (!place.occupee() && place.type() == TypePlace.ELECTRIQUE) {
                dallesElectriquesLibres.add(sol);
            }
        }
    }

    private static Color couleurLedLibre(TypePlace type) {
        return switch (type) {
            case VIP -> Color.web("#f1c40f");
            case HANDICAPE -> Color.web("#6366F1");
            case ELECTRIQUE -> Color.web("#22D3EE");
            case STANDARD -> Color.web("#39FF88");
        };
    }

    // ------------------------------------------------------------------
    // Feedback visuel de jeu : textes flottants, balayage laser
    // ------------------------------------------------------------------

    /** Texte flottant qui monte en fondu (gains, refus, succès). */
    public void texteFlottant(String message, Color couleur, double x, double y) {
        Text texte = new Text(x, y, message);
        texte.setFont(Font.font("Segoe UI", javafx.scene.text.FontWeight.BOLD, 16));
        texte.setFill(couleur);
        texte.setEffect(new javafx.scene.effect.DropShadow(8, couleur));
        getChildren().add(texte);

        TranslateTransition montee = new TranslateTransition(Duration.millis(1300), texte);
        montee.setByY(-46);
        javafx.animation.FadeTransition fondu =
                new javafx.animation.FadeTransition(Duration.millis(1300), texte);
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        javafx.animation.ParallelTransition ensemble =
                new javafx.animation.ParallelTransition(montee, fondu);
        ensemble.setOnFinished(e -> getChildren().remove(texte));
        ensemble.play();
    }

    /** Texte flottant au-dessus de la barrière d'entrée. */
    public void texteFlottantEntree(String message, Color couleur) {
        texteFlottant(message, couleur, ALLEE_X - 60, Y_BARRIERE_ENTREE - 30);
    }

    /** Texte flottant au-dessus de la barrière de sortie. */
    public void texteFlottantSortie(String message, Color couleur) {
        texteFlottant(message, couleur, SORTIE_X - 60, Y_BARRIERE_SORTIE - 30);
    }

    /** Texte flottant centré sur le plateau (succès débloqués). */
    public void texteFlottantCentre(String message, Color couleur) {
        texteFlottant(message, couleur, 330, 360);
    }

    /**
     * Balayage laser de maintenance : barre lumineuse traversant le plateau,
     * puis exécution du nettoyage fourni.
     */
    public void balayageLaser(Runnable apresBalayage) {
        Rectangle laser = new Rectangle(0, 8, 6, getPrefHeight() - 16);
        laser.setFill(Color.web("#22D3EE", 0.85));
        laser.setEffect(new javafx.scene.effect.DropShadow(26, Color.web("#22D3EE")));
        getChildren().add(laser);

        TranslateTransition balayage = new TranslateTransition(Duration.millis(900), laser);
        balayage.setFromX(0);
        balayage.setToX(getPrefWidth() - 6);
        balayage.setOnFinished(e -> {
            getChildren().remove(laser);
            apresBalayage.run();
        });
        jouer(balayage);
        balayage.play();
    }

    /** Retire instantanément toutes les voitures du plateau (maintenance). */
    public void viderInstantane() {
        for (VoitureSprite sprite : List.copyOf(voitures.values())) {
            retirerVoiture(sprite);
        }
        plaquesGarees.clear();
    }

    // ------------------------------------------------------------------
    // API publique (fil JavaFX uniquement)
    // ------------------------------------------------------------------

    public void setOnVoitureCliquee(Consumer<String> callback) {
        this.onVoitureCliquee = callback;
    }

    /** Change la vitesse de toutes les animations en cours et à venir. */
    public void setVitesse(double multiplicateur) {
        this.vitesse = multiplicateur;
        animationsActives.forEach(a -> a.setRate(multiplicateur));
    }

    /** Plaques dont la voiture est entièrement garée (animation terminée). */
    public List<String> plaquesGarees() {
        return List.copyOf(plaquesGarees);
    }

    /**
     * Anime l'arrivée d'un véhicule accepté : trajet jusqu'à la barrière,
     * arrêt le temps de la négociation, levée de barrière, allée, virage à 90°
     * et insertion dans la place {@code idPlace}.
     */
    public void animerArrivee(Vehicule vehicule, int idPlace, Runnable onGaree) {
        demanderEntree(() -> jouerArrivee(vehicule, idPlace, onGaree));
    }

    /** Anime un véhicule refusé : arrêt à la barrière, feu rouge, demi-tour. */
    public void animerRefus(Vehicule vehicule) {
        demanderEntree(() -> jouerRefus(vehicule));
    }

    /**
     * Anime le départ d'un véhicule : marche arrière hors de la place, allée,
     * voie de sortie, arrêt à la barrière pour le règlement, puis sortie.
     */
    public void animerDepart(String plaque, Runnable onSorti) {
        VoitureSprite sprite = voitures.get(plaque);
        if (sprite == null) {
            onSorti.run();
            return;
        }
        plaquesGarees.remove(plaque);
        jouerDepart(sprite, onSorti);
    }

    /** Fait clignoter la place occupée par la plaque donnée (recherche). */
    public void surlignerPlaque(String plaque) {
        parking.rechercherParPlaque(plaque).ifPresent(place -> {
            Rectangle sol = rectanglesPlaces.get(place.id());
            if (sol != null) {
                FillTransition flash = new FillTransition(Duration.millis(300), sol,
                        Color.web("#4da3ff"), (Color) sol.getFill());
                flash.setCycleCount(6);
                flash.setAutoReverse(true);
                jouer(flash);
                flash.play();
            }
        });
    }

    /** Voitures présentes à l'écran (garées ou en manœuvre). */
    public int nombreDeVoituresVisibles() {
        return voitures.size();
    }

    // ------------------------------------------------------------------
    // Séquences d'animation
    // ------------------------------------------------------------------

    private void jouerArrivee(Vehicule vehicule, int idPlace, Runnable onGaree) {
        Parking.EtatPlace place = parking.etatDesPlaces().get(idPlace);
        double slotX = xPlace(place.colonne()) + SLOT_W / 2;
        double slotY = yPlace(place.rangee()) + SLOT_H / 2;
        double alleeY = centreAlleeY(place.rangee());

        VoitureSprite sprite = nouvelleVoiture(vehicule);
        sprite.allumerCones(true);
        double r = RAYON_VIRAGE;

        // 1) Arrivée jusqu'à la barrière d'entrée (freinage doux)
        SequentialTransition approche = new SequentialTransition(
                freinage(sprite, ALLEE_X, Y_SPAWN, ALLEE_X, Y_STOP_ENTREE));
        approche.setOnFinished(e -> {
            sprite.clignoterStops();
            // 2) Temps de négociation à la barrière, puis feu vert et levée
            PauseTransition negociation = new PauseTransition(Duration.millis(700));
            negociation.setOnFinished(e2 -> {
                barriereEntree.ouvrir();
                // 3) Traversée, allée, virages incurvés et insertion en douceur
                SequentialTransition trajet = new SequentialTransition(
                        translation(sprite, ALLEE_X, Y_STOP_ENTREE, ALLEE_X, alleeY + r),
                        virage(sprite, 90, ALLEE_X, alleeY + r, ALLEE_X + r, alleeY),
                        translation(sprite, ALLEE_X + r, alleeY, slotX - r, alleeY),
                        virage(sprite, 0, slotX - r, alleeY, slotX, alleeY - r),
                        freinage(sprite, slotX, alleeY - r, slotX, slotY));
                trajet.setOnFinished(e3 -> {
                    sprite.allumerCones(false);
                    sprite.clignoterStops();
                    plaquesGarees.add(vehicule.getImmatriculation());
                    terminerEntree();
                    onGaree.run();
                });
                jouer(trajet);
                trajet.play();
            });
            jouer(negociation);
            negociation.play();
        });
        jouer(approche);
        approche.play();
    }

    private void jouerRefus(Vehicule vehicule) {
        VoitureSprite sprite = nouvelleVoiture(vehicule);
        sprite.allumerCones(true);
        SequentialTransition approche = new SequentialTransition(
                freinage(sprite, ALLEE_X, Y_SPAWN, ALLEE_X, Y_STOP_ENTREE));
        approche.setOnFinished(e -> {
            sprite.clignoterStops();
            sprite.allumerCones(false);
            barriereEntree.clignoterRouge();
            PauseTransition attente = new PauseTransition(Duration.millis(900));
            attente.setOnFinished(e2 -> {
                // Marche arrière : la voiture repart par où elle est venue
                TranslateTransition recul = translation(sprite,
                        ALLEE_X, Y_STOP_ENTREE, ALLEE_X, Y_EVASION);
                recul.setOnFinished(e3 -> {
                    retirerVoiture(sprite);
                    terminerEntree();
                });
                jouer(recul);
                recul.play();
            });
            jouer(attente);
            attente.play();
        });
        jouer(approche);
        approche.play();
    }

    private void jouerDepart(VoitureSprite sprite, Runnable onSorti) {
        double x = sprite.getTranslateX();
        double y = sprite.getTranslateY();
        int rangee = rangeeLaPlusProche(y);
        double alleeY = centreAlleeY(rangee);
        double r = RAYON_VIRAGE;
        // Sur la dernière rangée, l'allée touche presque la barrière de sortie
        double yApresVirage = Math.min(alleeY + r, Y_STOP_SORTIE);

        // 1) Marche arrière hors de la place (feux stop), jusqu'à l'allée
        sprite.clignoterStops();
        TranslateTransition recul = translation(sprite, x, y, x, alleeY);
        recul.setOnFinished(e -> {
            sprite.allumerCones(true);
            // 2) Virages incurvés vers la voie de sortie, freinage à la barrière
            SequentialTransition versSortie = new SequentialTransition(
                    virage(sprite, 90, x, alleeY, x + r, alleeY),
                    translation(sprite, x + r, alleeY, SORTIE_X - r, alleeY),
                    virage(sprite, 180, SORTIE_X - r, alleeY, SORTIE_X, yApresVirage),
                    freinage(sprite, SORTIE_X, yApresVirage, SORTIE_X, Y_STOP_SORTIE));
            versSortie.setOnFinished(e2 -> demanderSortie(() -> {
                sprite.clignoterStops();
                // 3) Règlement à la barrière de sortie, puis départ définitif
                PauseTransition reglement = new PauseTransition(Duration.millis(600));
                reglement.setOnFinished(e3 -> {
                    barriereSortie.ouvrir();
                    TranslateTransition evasion = translation(sprite,
                            SORTIE_X, Y_STOP_SORTIE, SORTIE_X, Y_EVASION);
                    evasion.setOnFinished(e4 -> {
                        retirerVoiture(sprite);
                        terminerSortie();
                        onSorti.run();
                    });
                    jouer(evasion);
                    evasion.play();
                });
                jouer(reglement);
                reglement.play();
            }));
            jouer(versSortie);
            versSortie.play();
        });
        jouer(recul);
        recul.play();
    }

    // ------------------------------------------------------------------
    // Files d'attente aux barrières (une voiture à la fois par barrière)
    // ------------------------------------------------------------------

    private void demanderEntree(Runnable tache) {
        if (entreeOccupee) {
            fileEntree.add(tache);
        } else {
            entreeOccupee = true;
            tache.run();
        }
    }

    private void terminerEntree() {
        Runnable suivante = fileEntree.poll();
        if (suivante != null) {
            suivante.run();
        } else {
            entreeOccupee = false;
            barriereEntree.fermer();
        }
    }

    private void demanderSortie(Runnable tache) {
        if (sortieOccupee) {
            fileSortie.add(tache);
        } else {
            sortieOccupee = true;
            tache.run();
        }
    }

    private void terminerSortie() {
        Runnable suivante = fileSortie.poll();
        if (suivante != null) {
            suivante.run();
        } else {
            sortieOccupee = false;
            barriereSortie.fermer();
        }
    }

    // ------------------------------------------------------------------
    // Aides
    // ------------------------------------------------------------------

    private VoitureSprite nouvelleVoiture(Vehicule vehicule) {
        VoitureSprite sprite = new VoitureSprite(vehicule.getImmatriculation(), vehicule.isAbonne());
        sprite.setTranslateX(ALLEE_X);
        sprite.setTranslateY(Y_SPAWN);
        sprite.setOnMouseClicked(e -> onVoitureCliquee.accept(sprite.getPlaque()));
        voitures.put(vehicule.getImmatriculation(), sprite);
        getChildren().add(sprite);
        return sprite;
    }

    private void retirerVoiture(VoitureSprite sprite) {
        voitures.remove(sprite.getPlaque());
        getChildren().remove(sprite);
    }

    private TranslateTransition translation(VoitureSprite sprite,
                                            double deX, double deY, double versX, double versY) {
        double distance = Math.hypot(versX - deX, versY - deY);
        TranslateTransition transition = new TranslateTransition(
                Duration.seconds(Math.max(0.15, distance / VITESSE_PX_S)), sprite);
        transition.setFromX(deX);
        transition.setFromY(deY);
        transition.setToX(versX);
        transition.setToY(versY);
        return transition;
    }

    private RotateTransition rotation(VoitureSprite sprite, double angle) {
        RotateTransition transition = new RotateTransition(Duration.millis(260), sprite);
        transition.setToAngle(angle);
        return transition;
    }

    /** Virage incurvé : rotation et déplacement simultanés (illusion d'arc). */
    private javafx.animation.ParallelTransition virage(VoitureSprite sprite, double angle,
                                                       double deX, double deY,
                                                       double versX, double versY) {
        TranslateTransition deplacement = translation(sprite, deX, deY, versX, versY);
        deplacement.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);
        return new javafx.animation.ParallelTransition(deplacement, rotation(sprite, angle));
    }

    /** Segment avec décélération douce (arrivée sur place ou barrière). */
    private TranslateTransition freinage(VoitureSprite sprite, double deX, double deY,
                                         double versX, double versY) {
        TranslateTransition transition = translation(sprite, deX, deY, versX, versY);
        transition.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
        transition.setDuration(transition.getDuration().multiply(1.35));
        return transition;
    }

    /** Enregistre l'animation pour appliquer la vitesse courante et future. */
    private void jouer(Animation animation) {
        animation.setRate(vitesse);
        animationsActives.add(animation);
        animation.statusProperty().addListener((obs, avant, statut) -> {
            if (statut == Animation.Status.STOPPED) {
                animationsActives.remove(animation);
            }
        });
    }

    private int rangeeLaPlusProche(double y) {
        int meilleure = 0;
        double ecartMin = Double.MAX_VALUE;
        for (int r = 0; r < rangees; r++) {
            double ecart = Math.abs(yPlace(r) + SLOT_H / 2 - y);
            if (ecart < ecartMin) {
                ecartMin = ecart;
                meilleure = r;
            }
        }
        return meilleure;
    }

    private static double xPlace(int colonne) {
        return X0 + colonne * COL_PITCH;
    }

    private static double yPlace(int rangee) {
        return Y0 + rangee * ROW_PITCH;
    }

    private static double centreAlleeY(int rangee) {
        return yPlace(rangee) + SLOT_H + AISLE_H / 2;
    }

    private static Rectangle rectangle(double x, double y, double l, double h, Color fond) {
        Rectangle rect = new Rectangle(x, y, l, h);
        rect.setFill(fond);
        return rect;
    }

    private Polygon fleche(double x, double y, double angle) {
        Polygon pointe = new Polygon(0.0, -10.0, 7.0, 4.0, -7.0, 4.0);
        pointe.setFill(Color.web("#22D3EE", 0.55));
        pointe.setEffect(new javafx.scene.effect.DropShadow(7, Color.web("#22D3EE")));
        pointe.setTranslateX(x);
        pointe.setTranslateY(y);
        pointe.setRotate(angle);
        fleches.add(pointe);
        return pointe;
    }

    /**
     * Boucle d'animation continue ({@link javafx.animation.AnimationTimer},
     * synchronisée sur les 60 impulsions/s de JavaFX) : pulsation cyan des
     * bornes de recharge libres, scintillement des micro-étoiles VIP et
     * vague lumineuse des chevrons de circulation.
     */
    private void demarrerPulsations() {
        javafx.animation.AnimationTimer pulsations = new javafx.animation.AnimationTimer() {
            @Override
            public void handle(long maintenant) {
                double t = maintenant / 1_000_000_000.0;
                double pulsation = 0.5 + 0.5 * Math.sin(t * 4);
                for (Rectangle dalle : dallesElectriquesLibres) {
                    ((javafx.scene.effect.DropShadow) dalle.getEffect())
                            .setRadius(8 + 10 * pulsation);
                }
                for (int i = 0; i < etoilesVip.size(); i++) {
                    etoilesVip.get(i).setOpacity(0.25 + 0.75 * Math.abs(Math.sin(t * 3 + i * 1.7)));
                }
                for (int i = 0; i < fleches.size(); i++) {
                    fleches.get(i).setOpacity(0.30 + 0.55 * Math.abs(Math.sin(t * 2.5 - i * 0.9)));
                }
            }
        };
        pulsations.start();
    }

    private Text etiquetteVoie(String texte, double x, double y) {
        Text etiquette = new Text(x, y, texte);
        etiquette.setFill(Color.web("#ffffff", 0.6));
        etiquette.setFont(Font.font("Segoe UI", 13));
        return etiquette;
    }

    private static String pictogramme(TypePlace type) {
        return switch (type) {
            case VIP -> "★";
            case HANDICAPE -> "♿";
            case ELECTRIQUE -> "⚡";
            case STANDARD -> "";
        };
    }

    private static Color couleurMarquage(TypePlace type) {
        return switch (type) {
            case VIP -> Color.web("#f1c40f");
            case HANDICAPE -> Color.web("#4da3ff");
            case ELECTRIQUE -> Color.web("#2ecc71");
            case STANDARD -> Color.web("#e8edf4", 0.8);
        };
    }

    private static Color teinteDeFond(TypePlace type) {
        return switch (type) {
            case VIP -> Color.web("#f1c40f", 0.10);
            case HANDICAPE -> Color.web("#4da3ff", 0.12);
            case ELECTRIQUE -> Color.web("#2ecc71", 0.10);
            case STANDARD -> Color.web("#ffffff", 0.04);
        };
    }

    // ------------------------------------------------------------------
    // Barrière pivotante avec feu bicolore
    // ------------------------------------------------------------------

    private class Barriere extends Group {

        private final RotateTransition mouvement;
        private final Circle feu;
        private boolean ouverte;

        Barriere(double x, double y, double longueur) {
            Rectangle socle = new Rectangle(x - 8, y - 9, 10, 18);
            socle.setFill(Color.web("#5b6672"));
            socle.setArcWidth(4);
            socle.setArcHeight(4);

            Rectangle bras = new Rectangle(x, y - 3.5, longueur, 7);
            bras.setArcWidth(6);
            bras.setArcHeight(6);
            bras.setFill(Color.web("#e8edf4"));
            bras.setStroke(Color.web("#e74c3c"));
            bras.setStrokeWidth(1.5);
            // Pivot sur l'extrémité gauche du bras
            javafx.scene.transform.Rotate pivot = new javafx.scene.transform.Rotate(0, x, y);
            bras.getTransforms().add(pivot);

            feu = new Circle(x - 3, y - 22, 7, Color.web("#e74c3c"));
            feu.setStroke(Color.web("#10161f"));
            feu.setStrokeWidth(2);

            mouvement = new RotateTransition(Duration.millis(450), bras);
            mouvement.setAxis(javafx.scene.transform.Rotate.Z_AXIS);

            // RotateTransition pivote autour du centre : on anime plutôt l'angle du pivot
            mouvement.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);
            mouvement.currentTimeProperty().addListener((obs, avant, temps) -> {
                double progression = temps.toMillis() / mouvement.getDuration().toMillis();
                double cible = ouverte ? -80 : 0;
                double origine = ouverte ? 0 : -80;
                pivot.setAngle(origine + (cible - origine) * Math.min(1, progression));
            });

            getChildren().addAll(socle, bras, feu);
        }

        void ouvrir() {
            if (ouverte) {
                return;
            }
            ouverte = true;
            feu.setFill(Color.web("#2ecc71"));
            mouvement.playFromStart();
        }

        void fermer() {
            if (!ouverte) {
                return;
            }
            ouverte = false;
            feu.setFill(Color.web("#e74c3c"));
            mouvement.playFromStart();
        }

        void clignoterRouge() {
            FillTransition clignotement = new FillTransition(Duration.millis(150), feu,
                    Color.web("#e74c3c"), Color.web("#7a1f1f"));
            clignotement.setCycleCount(6);
            clignotement.setAutoReverse(true);
            clignotement.play();
        }
    }
}
