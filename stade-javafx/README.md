# Stade Privé – espace client (JavaFX) – Membre B

Écrans client : connexion/inscription, accueil, calendrier, options + récapitulatif, paiement simulé,
confirmation, mes réservations (annulation + remboursement), profil.

## Lancer
Prérequis : JDK 17+ et Maven. Puis :

    mvn javafx:run

## Structure
- `App.java` : fenêtre, en-tête, navigation, compte à rebours du verrou (10 min), messages.
- `ui/` : un fichier par écran + `UI` (fabriques), `Stepper`, `RecapPane`, `Session`.
- `service/BookingService.java` : règles de gestion (RG-01 à RG-10) sur des données en mémoire.
  Quand le Membre A livre les DAO, gardez les signatures et remplacez le corps des méthodes.
- `resources/.../style.css` : charte graphique (couleurs, boutons, états des créneaux).

## Démo
Date simulée : 28 nov. 2026, 08:30 (puis temps réel). Compte : client@demo.tn + n'importe quel mot de passe.
Deux réservations existent : une à 2 h 30 (0 %) et une à 34 h (100 %).
Réservez un créneau ce soir pour voir le cas 50 %.
