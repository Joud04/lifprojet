# Parkings intelligents

Simulation JavaFX de parkings intelligents : allocation de places typées
(standard, VIP, handicapé, électrique), négociation tarifaire à l'entrée,
facturation à la sortie et tableau de bord temps réel.

## Prérequis

- JDK 21 ou plus récent
- Maven 3.8+

## Lancer l'application

```bash
mvn javafx:run
```

## Lancer les tests

```bash
mvn test
```

## Architecture

```
src/main/java/sa4/gestion_parkings/
├── core/                      # Moteur métier, sans dépendance JavaFX
│   ├── Parking.java           # Parking thread-safe : entrées, sorties, recherche, statistiques
│   ├── Slot.java              # Place typée (rangée, colonne)
│   ├── Vehicule.java          # Véhicule immuable
│   ├── Ticket.java            # Ticket délivré à l'entrée
│   ├── Facture.java           # Facture émise à la sortie
│   ├── ResultatEntree.java    # Résultat d'entrée avec motif de refus explicite
│   ├── ChargeurVehicules.java # Lecture tolérante du fichier CSV de véhicules
│   ├── strategy/              # Stratégies d'allocation (place la plus proche…)
│   ├── pricing/               # Politique tarifaire (week-end, nuit, abonnés, saturation)
│   └── negotiation/           # Stratégies de négociation (standard, dynamique)
└── ui/                        # Interface JavaFX
    ├── MainApp.java           # Accueil + carte interactive des villes
    ├── SimulationView.java    # Tableau de bord de simulation
    └── GrilleParking.java     # Grille temps réel d'un parking
```

## Règles métier

- **Allocation** : chaque véhicule reçoit la place libre la plus proche de
  l'entrée compatible avec son besoin. Les places handicapées, VIP et
  électriques sont réservées ; en cas de saturation de leur type, les
  véhicules concernés se rabattent sur une place standard.
- **Tarification** : majoration week-end (+5 €) et nuit (+2 €), réduction
  abonné (-40 %), majoration de saturation (+25 % dès 75 % d'occupation).
- **Négociation** : le parking baisse son tarif de 5 % par tour, le véhicule
  relève son offre de 5 %, sur 3 tours maximum. La variante « dynamique »
  ajoute des remises aléatoires préalables.
- **Facturation** : toute heure entamée est due, minimum une heure.

## Données

`src/main/resources/data/vehicules.txt` — format CSV :
`immatriculation,type,abonne,prixPropose[,besoinPlace]`.
