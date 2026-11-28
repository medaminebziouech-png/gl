package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Option;

/** Écran Options et récapitulatif (UC4 étapes 4 et 5, BF-09, BF-10). */
public class OptionsView extends VBox {

    public OptionsView(App app) {
        super(22);
        var ses = app.ses();
        if (ses.hour == null) {            // pas de créneau verrouillé : retour au calendrier
            getChildren().add(UI.button("Choisir un créneau", "", app::showCalendar));
            return;
        }
        RecapPane recap = new RecapPane(app);

        VBox list = new VBox(12);
        for (Option o : app.svc().options()) {
            CheckBox cb = new CheckBox();
            cb.getStyleClass().add("opt-card");
            cb.setSelected(ses.options.contains(o));
            cb.setMaxWidth(Double.MAX_VALUE);
            HBox content = new HBox(new VBox(2, UI.label(o.label(), "strong"), UI.label(o.desc(), "hint")),
                    UI.spacer(), UI.label("+ " + UI.money(o.prix()), "strong"));
            content.setAlignment(Pos.CENTER_LEFT);
            content.prefWidthProperty().bind(cb.widthProperty().subtract(90));
            cb.setGraphic(content);
            cb.setGraphicTextGap(14);
            if (cb.isSelected()) cb.getStyleClass().add("opt-card-on");
            cb.selectedProperty().addListener((obs, was, is) -> {
                if (is) { ses.options.add(o); cb.getStyleClass().add("opt-card-on"); }
                else { ses.options.remove(o); cb.getStyleClass().remove("opt-card-on"); }
                recap.refresh();
            });
            list.getChildren().add(cb);
        }

        HBox actions = new HBox(12, UI.button("Modifier le créneau", "btn-ghost", app::showCalendar), UI.spacer(),
                UI.button("Continuer vers le paiement", "", app::showPayment));
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(20,
                new VBox(4, UI.label("Options", "h1"),
                        UI.label("Ajoutez des suppléments à votre réservation. Ils sont facultatifs.", "hint")),
                list, actions);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox row = new HBox(28, left, recap);
        row.setAlignment(Pos.TOP_LEFT);
        getChildren().addAll(new Stepper(2), row);
    }
}
