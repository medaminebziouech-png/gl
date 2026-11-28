package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Refund;
import tn.isitcom.stade.model.Reservation;
import tn.isitcom.stade.model.Statut;
import tn.isitcom.stade.service.BookingService;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Écran Mes réservations : onglets À venir, Passées, Annulées, et annulation avec remboursement (UC6, UC7). */
public class MyBookingsView extends VBox {
    private final App app;
    private final VBox list = new VBox(14);
    private Statut tab = Statut.CONFIRMEE;

    public MyBookingsView(App app) {
        super(22);
        this.app = app;
        var svc = app.svc();

        Label chip = UI.label(svc.activeCount() + " sur " + BookingService.MAX_ACTIVE + " réservations actives");
        HBox chipBox = new HBox(chip);
        chipBox.getStyleClass().addAll("chip", svc.activeCount() >= BookingService.MAX_ACTIVE ? "chip-warn" : "chip-ok");
        chipBox.setMaxWidth(Region.USE_PREF_SIZE);

        HBox title = new HBox(new VBox(4, UI.label("Mes réservations", "h1"),
                UI.label("Annulation gratuite jusqu'à 24 h avant le créneau, puis remboursement partiel ou nul.", "hint")),
                UI.spacer(), chipBox);
        title.setAlignment(Pos.BOTTOM_LEFT);

        ToggleGroup g = new ToggleGroup();
        HBox tabs = new HBox(4,
                tabButton(g, "À venir", Statut.CONFIRMEE), tabButton(g, "Passées", Statut.TERMINEE), tabButton(g, "Annulées", Statut.ANNULEE));
        tabs.setStyle("-fx-border-color: transparent transparent #D9D5C6 transparent; -fx-border-width: 0 0 1.5 0;");
        ((ToggleButton) tabs.getChildren().get(0)).setSelected(true);

        getChildren().addAll(title, tabs, list);
        refresh();
    }

    private ToggleButton tabButton(ToggleGroup g, String text, Statut s) {
        int count = app.svc().reservations(s).size();
        ToggleButton b = new ToggleButton(text + " (" + count + ")");
        b.getStyleClass().add("tab-btn");
        b.setToggleGroup(g);
        b.selectedProperty().addListener((o, was, is) -> {
            if (is) { tab = s; refresh(); } else if (g.getSelectedToggle() == null) b.setSelected(true);
        });
        return b;
    }

    private void refresh() {
        list.getChildren().clear();
        List<Reservation> items = app.svc().reservations(tab);
        if (items.isEmpty()) {
            String msg = tab == Statut.CONFIRMEE ? "Aucune réservation à venir."
                    : tab == Statut.TERMINEE ? "Aucune réservation passée." : "Aucune réservation annulée.";
            VBox empty = UI.card(UI.label(msg, "h3"), UI.button("Réserver un créneau", "", app::showCalendar));
            empty.setAlignment(Pos.CENTER);
            list.getChildren().add(empty);
            return;
        }
        for (Reservation r : items) list.getChildren().add(card(r));
    }

    private HBox card(Reservation r) {
        var svc = app.svc();
        Label day = UI.label(String.valueOf(r.date.getDayOfMonth()), "h1");
        Label mon = UI.label(r.date.format(DateTimeFormatter.ofPattern("MMM", Locale.FRENCH)).toUpperCase(), "hint");
        VBox dateBlock = new VBox(0, day, mon);
        dateBlock.getStyleClass().add("date-block");

        String[] st = switch (r.statut) {
            case CONFIRMEE -> new String[]{"Confirmée", "chip-ok"};
            case TERMINEE -> new String[]{"Terminée", ""};
            default -> new String[]{"Annulée", "chip-no"};
        };
        HBox chip = new HBox(UI.label(st[0]));
        chip.getStyleClass().add("chip");
        if (!st[1].isEmpty()) chip.getStyleClass().add(st[1]);
        chip.setMaxWidth(Region.USE_PREF_SIZE);

        String opts = r.options.isEmpty() ? "Sans option" : String.join(", ", r.options);
        VBox mid = new VBox(4,
                UI.hbox(10, UI.label(svc.terrain(r.terrainId).nom(), "h3"), chip),
                UI.label(RecapPane.longDate(r.date) + " · " + UI.hourRange(r.hour)),
                UI.label("Code " + r.code + " · " + opts, "hint"));
        HBox.setHgrow(mid, Priority.ALWAYS);

        VBox right = new VBox(8, UI.label(UI.money(r.total), "h3"));
        right.setAlignment(Pos.CENTER_RIGHT);
        if (r.statut == Statut.CONFIRMEE) {
            Refund f = svc.refund(r);
            right.getChildren().addAll(UI.button("Annuler", "btn-outdanger", () -> confirmCancel(r)),
                    UI.label("Remboursable : " + UI.money(f.amount()) + " (" + Math.round(f.rate() * 100) + " %)", "hint"));
        } else if (r.statut == Statut.ANNULEE) {
            right.getChildren().add(UI.label("Remboursé : " + UI.money(r.refunded), "hint"));
        }

        HBox card = new HBox(20, dateBlock, mid, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        return card;
    }

    /** Fenêtre de confirmation : affiche le délai, la règle appliquée et le montant remboursé. */
    private void confirmCancel(Reservation r) {
        var svc = app.svc();
        Refund f = svc.refund(r);
        double h = f.hours();
        String delay = h >= 24 ? (int) (h / 24) + " j " + (int) (h % 24) + " h"
                : (int) h + " h " + String.format("%02d", Math.round((h % 1) * 60)) + " min";

        VBox rules = new VBox(4,
                rule("Plus de 24 h avant", "100 %", "RG-04", f.rule()),
                rule("Entre 24 h et 6 h", "50 %", "RG-05", f.rule()),
                rule("Moins de 6 h", "0 %", "RG-06", f.rule()));
        HBox refund = new HBox(UI.label("Montant remboursé", "strong"), UI.spacer(), UI.label(UI.money(f.amount()), "big-price"));
        refund.setAlignment(Pos.CENTER_LEFT);
        refund.getStyleClass().add("refund-box");

        VBox content = new VBox(16,
                new VBox(2, UI.label(svc.terrain(r.terrainId).nom(), "strong"),
                        UI.label(RecapPane.longDate(r.date) + " · " + UI.hourRange(r.hour)),
                        UI.label("Code " + r.code + " · payé : " + UI.money(r.paid), "hint")),
                UI.label("Il reste " + delay + " avant le créneau.", "hint"),
                rules, refund,
                UI.label("Le créneau sera aussitôt remis à disposition des autres clients.", "hint"));
        content.setPrefWidth(480);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Annuler cette réservation ?");
        d.setHeaderText("Annuler cette réservation ?");
        DialogPane dp = d.getDialogPane();
        dp.getStylesheets().addAll(getScene().getStylesheets());
        ButtonType keep = new ButtonType("Garder ma réservation", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType ok = new ButtonType("Confirmer l'annulation", ButtonBar.ButtonData.OK_DONE);
        dp.getButtonTypes().addAll(keep, ok);
        dp.setContent(content);
        dp.lookupButton(keep).getStyleClass().addAll("btn", "btn-ghost");
        dp.lookupButton(ok).getStyleClass().addAll("btn", "btn-danger");

        Optional<ButtonType> res = d.showAndWait();
        if (res.isPresent() && res.get() == ok) {
            Refund done = svc.cancel(r.id);
            app.toast("Réservation annulée. Remboursement : " + UI.money(done.amount()) + ". Le créneau est libéré.");
            app.showMine();
        }
    }

    private static HBox rule(String label, String rate, String code, String active) {
        HBox row = new HBox(12, UI.label(label), UI.spacer(), UI.label(rate, "strong"), UI.label(code, "hint"));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("rule-row");
        if (code.equals(active)) row.getStyleClass().add("rule-on");
        return row;
    }
}
