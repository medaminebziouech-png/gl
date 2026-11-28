package tn.isitcom.stade.ui;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Option;
import tn.isitcom.stade.service.BookingService;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Récapitulatif de la réservation en cours (BF-10) avec le compte à rebours du verrou (BF-08). */
public class RecapPane extends VBox {
    private final App app;

    public RecapPane(App app) {
        super(16);
        this.app = app;
        getStyleClass().add("card");
        setPrefWidth(380);
        setMinWidth(380);
        setMaxWidth(380);
        refresh();
    }

    public static String longDate(java.time.LocalDate d) {
        String s = d.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH));
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** À rappeler après chaque changement d'option. */
    public void refresh() {
        var ses = app.ses();
        var svc = app.svc();
        int h = ses.hour == null ? 0 : ses.hour;
        getChildren().clear();

        double base = svc.basePrice(ses.terrainId, ses.date, h);
        double total = svc.total(ses.terrainId, ses.date, h, ses.options);
        String tarif = (svc.isWeekend(ses.date) ? "week-end" : "semaine") + " · " + (h >= 18 ? "soir" : "jour");

        getChildren().addAll(
                UI.label("Récapitulatif", "h2"),
                new VBox(2, UI.label(svc.terrain(ses.terrainId).nom(), "h3"),
                        UI.label(longDate(ses.date)), UI.label(UI.hourRange(h))),
                UI.separator(),
                line("Tarif " + tarif, UI.money(base)));
        for (Option o : ses.options) getChildren().add(line(o.label(), UI.money(o.prix())));
        getChildren().add(UI.separator());
        HBox totalRow = new HBox(UI.label("Total", "strong"), UI.spacer(), UI.label(UI.money(total), "big-price"));
        totalRow.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(totalRow);

        Label lockText = UI.label("", "strong");
        lockText.textProperty().bind(Bindings.createStringBinding(
                () -> UI.mmss(app.lockLeft().get()), app.lockLeft()));
        ProgressBar bar = new ProgressBar();
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.progressProperty().bind(app.lockLeft().divide((double) BookingService.LOCK_SECONDS));
        VBox lock = new VBox(8,
                new HBox(UI.label("Créneau verrouillé pour vous", "strong"), UI.spacer(), lockText),
                bar,
                UI.label("Passé ce délai, le créneau est remis à disposition.", "hint"));
        lock.getStyleClass().add("lock-box");
        getChildren().add(lock);
    }

    private HBox line(String left, String right) {
        return new HBox(UI.label(left), UI.spacer(), UI.label(right, "strong"));
    }
}
