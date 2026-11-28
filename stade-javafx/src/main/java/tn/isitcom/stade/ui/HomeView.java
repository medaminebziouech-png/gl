package tn.isitcom.stade.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Terrain;

/** Écran Accueil : présentation du stade, terrains avec tarifs, règles d'annulation (BF-04, BF-05). */
public class HomeView extends VBox {

    public HomeView(App app) {
        super(40);

        // ----- bandeau principal -----
        VBox text = new VBox(16,
                UI.label("LOCATION DE TERRAINS", "eyebrow"),
                UI.label("Votre match, réservé en quelques clics.", "h1", "on-dark"),
                UI.label("Consultez les disponibilités en temps réel, choisissez vos options et recevez votre code de réservation. "
                        + "Un créneau n'est jamais attribué deux fois.", "on-dark-muted"),
                UI.hbox(12, UI.button("Réserver un créneau", "btn-lime", app::showCalendar)));
        text.setPrefWidth(520);
        HBox hero = new HBox(32, text, UI.spacer(), UI.pitch(360, 210, true));
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero");

        // ----- informations pratiques -----
        HBox infos = UI.equalRow(16,
                info("Horaires", "10:00 – 23:00, 7 j / 7"),
                info("Durée d'un créneau", "60 minutes"),
                info("Adresse", "[Adresse du stade]"),
                info("Téléphone", "[Numéro du stade]"));

        // ----- terrains -----
        HBox cards = new HBox(20);
        for (Terrain t : app.svc().terrains()) {
            Region card = terrainCard(app, t);
            HBox.setHgrow(card, Priority.ALWAYS);
            ((Region) card).setPrefWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
            cards.getChildren().add(card);
        }
        VBox terrains = new VBox(18,
                UI.hbox(12, UI.label("Nos terrains", "h2"), UI.spacer(),
                        UI.label("Tarifs indicatifs, à valider avec le propriétaire.", "hint")),
                cards);

        // ----- parcours et règles -----
        VBox how = UI.card(UI.label("Comment ça marche", "h2"),
                step("1.", "Terrain, date et créneau", "Le créneau choisi est verrouillé pour vous pendant 10 minutes."),
                step("2.", "Options et récapitulatif", "Éclairage, vestiaires, arbitre, ballon, avec le prix total."),
                step("3.", "Paiement", "Acompte ou totalité."),
                step("4.", "Confirmation", "Un code de réservation unique, à présenter à l'accueil."));
        VBox rules = UI.card(UI.label("Annulation et remboursement", "h2"),
                rule("Plus de 24 h avant", "100 %", false),
                rule("Entre 24 h et 6 h", "50 %", false),
                rule("Moins de 6 h", "0 %", false),
                UI.label("Si le stade annule (maintenance, météo), vous êtes remboursé à 100 % et prévenu.", "hint"));

        getChildren().addAll(hero, infos, terrains, UI.equalRow(20, how, rules));
    }

    private static VBox info(String title, String value) {
        VBox v = UI.card(UI.label(title, "hint"), UI.label(value, "h3"));
        v.setSpacing(2);
        return v;
    }

    private static VBox step(String n, String title, String desc) {
        VBox v = new VBox(2, UI.label(n + " " + title, "strong"), UI.label(desc, "hint"));
        return v;
    }

    static HBox rule(String label, String rate, boolean on) {
        Label a = UI.label(label);
        Label b = UI.label(rate, "strong");
        HBox row = new HBox(12, a, UI.spacer(), b);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("rule-row");
        if (on) row.getStyleClass().add("rule-on");
        return row;
    }

    private Region terrainCard(App app, Terrain t) {
        int[] p = t.tarifs();
        VBox body = new VBox(12,
                new VBox(2, UI.label(t.nom(), "h3"), UI.label(t.desc(), "hint")),
                UI.hbox(8, UI.label(t.min() + " DT", "h2"), UI.label("à partir de, par créneau", "hint")),
                row("Semaine · jour / soir", p[0] + " / " + p[1] + " DT"),
                row("Week-end · jour / soir", p[2] + " / " + p[3] + " DT"));
        Button reserve = UI.button("Réserver ce terrain", "", () -> {
            app.ses().terrainId = t.id();
            app.showCalendar();
        });
        reserve.setMaxWidth(Double.MAX_VALUE);
        body.getChildren().add(reserve);
        body.setPadding(new Insets(20));

        VBox card = new VBox(UI.pitch(320, 150, false), body);
        card.setStyle("-fx-background-color: white; -fx-border-color: #D9D5C6; -fx-border-radius: 16; -fx-background-radius: 16;");
        return card;
    }

    private static HBox row(String k, String v) {
        HBox r = new HBox(UI.label(k, "hint"), UI.spacer(), UI.label(v, "strong"));
        return r;
    }
}
