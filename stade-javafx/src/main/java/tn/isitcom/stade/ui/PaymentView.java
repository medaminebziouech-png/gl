package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Reservation;

import java.util.ArrayList;

/** Écran Paiement simulé (UC5, BF-18). */
public class PaymentView extends VBox {

    public PaymentView(App app) {
        super(22);
        var ses = app.ses();
        var svc = app.svc();
        if (ses.hour == null) {
            getChildren().add(UI.button("Choisir un créneau", "", app::showCalendar));
            return;
        }
        RecapPane recap = new RecapPane(app);
        double total = svc.total(ses.terrainId, ses.date, ses.hour, ses.options);
        double acompte = svc.acompte(total);

        HBox error = new HBox(UI.label("Paiement refusé. Votre créneau reste verrouillé jusqu'à la fin du compte à rebours : vous pouvez réessayer."));
        error.getStyleClass().add("banner-err");
        UI.show(error, false);

        Button pay = new Button();
        pay.getStyleClass().add("btn");

        // ----- montant -----
        ToggleGroup amount = new ToggleGroup();
        RadioButton rTotal = choice(amount, "Totalité", "Vous n'avez plus rien à régler sur place.", UI.money(total));
        RadioButton rAcompte = choice(amount, "Acompte de 30 %", "Le reste est à régler à l'accueil du stade.", UI.money(acompte));
        (ses.payTotal ? rTotal : rAcompte).setSelected(true);
        Runnable updateLabel = () -> pay.setText("Payer " + UI.money(ses.payTotal ? total : acompte));
        rTotal.selectedProperty().addListener((o, a, b) -> { if (b) { ses.payTotal = true; updateLabel.run(); } });
        rAcompte.selectedProperty().addListener((o, a, b) -> { if (b) { ses.payTotal = false; updateLabel.run(); } });
        updateLabel.run();

        // ----- mode -----
        ToggleGroup mode = new ToggleGroup();
        RadioButton rCard = choice(mode, "Carte bancaire", "Paiement immédiat (simulé).", "");
        RadioButton rCash = choice(mode, "Espèces sur place", "Réglez à l'accueil, le jour du match.", "");
        (ses.payByCard ? rCard : rCash).setSelected(true);

        GridPane cardForm = new GridPane();
        cardForm.setHgap(14);
        cardForm.setVgap(14);
        cardForm.getStyleClass().add("card");
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(50);
        cardForm.getColumnConstraints().addAll(cc, cc);
        TextField num = new TextField();
        num.setPromptText("0000 0000 0000 0000");
        TextField holder = new TextField();
        TextField exp = new TextField();
        exp.setPromptText("MM/AA");
        TextField cvc = new TextField();
        cvc.setPromptText("123");
        cardForm.add(field("Numéro de carte", num), 0, 0, 2, 1);
        cardForm.add(field("Nom sur la carte", holder), 0, 1, 2, 1);
        cardForm.add(field("Expiration", exp), 0, 2);
        cardForm.add(field("Code CVC", cvc), 1, 2);
        UI.show(cardForm, ses.payByCard);
        rCard.selectedProperty().addListener((o, a, b) -> { if (b) { ses.payByCard = true; UI.show(cardForm, true); } });
        rCash.selectedProperty().addListener((o, a, b) -> { if (b) { ses.payByCard = false; UI.show(cardForm, false); } });

        // ----- actions -----
        pay.setOnAction(e -> {
            if (app.svc().lockSecondsLeft() <= 0) return;        // le verrou a expiré : App affichera l'alerte
            double paid = ses.payTotal ? total : acompte;
            Reservation r = svc.confirm(ses.terrainId, ses.date, ses.hour, new ArrayList<>(ses.options), paid);
            ses.last = r;
            ses.clearSelection();
            app.lockLeft().set(0);
            app.showConfirm(r);
        });
        Button refuse = UI.button("Simuler un refus", "btn-outdanger", () -> UI.show(error, true));
        HBox actions = new HBox(12, UI.button("Retour aux options", "btn-ghost", app::showOptions), UI.spacer(), refuse, pay);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(18,
                new VBox(4, UI.label("Paiement", "h1"),
                        UI.label("Paiement simulé : aucune donnée bancaire n'est transmise ni enregistrée.", "hint")),
                error,
                UI.label("Montant à régler maintenant", "strong"), rTotal, rAcompte,
                UI.label("Mode de paiement", "strong"), rCard, rCash,
                cardForm, actions);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox row = new HBox(28, left, recap);
        row.setAlignment(Pos.TOP_LEFT);
        getChildren().addAll(new Stepper(3), row);
    }

    private static VBox field(String label, TextField in) {
        return new VBox(6, UI.label(label, "strong"), in);
    }

    /** Carte-choix : bouton radio dont toute la surface est cliquable. */
    private static RadioButton choice(ToggleGroup g, String title, String desc, String price) {
        RadioButton rb = new RadioButton();
        rb.setToggleGroup(g);
        rb.getStyleClass().add("opt-card");
        rb.setMaxWidth(Double.MAX_VALUE);
        HBox content = new HBox(new VBox(2, UI.label(title, "strong"), UI.label(desc, "hint")),
                UI.spacer(), UI.label(price, "strong"));
        content.setAlignment(Pos.CENTER_LEFT);
        content.prefWidthProperty().bind(rb.widthProperty().subtract(90));
        rb.setGraphic(content);
        rb.setGraphicTextGap(14);
        rb.selectedProperty().addListener((o, a, b) -> {
            if (b) rb.getStyleClass().add("opt-card-on"); else rb.getStyleClass().remove("opt-card-on");
        });
        return rb;
    }
}
