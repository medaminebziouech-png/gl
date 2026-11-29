package tn.isitcom.stade.ui;

import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.SlotStatus;
import tn.isitcom.stade.model.Terrain;
import tn.isitcom.stade.service.BookingService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Écran Calendrier des disponibilités (UC1, UC4 étapes 1 à 3, BF-06 à BF-08). */
public class CalendarView extends VBox {
    private final App app;
    private final Label dateTitle = UI.label("", "h3");
    private final FlowPane slots = new FlowPane(12, 12);
    private final VBox summaryHolder = new VBox();

    public CalendarView(App app) {
        super(22);
        this.app = app;
        var svc = app.svc();
        var ses = app.ses();

        getChildren().addAll(
                new Stepper(1),
                new VBox(4, UI.label("Choisissez votre créneau", "h1"),
                        UI.label("Réservation possible jusqu'à 30 jours à l'avance, et au plus tard 2 h avant le début du créneau.", "hint")));

        if (ses.loggedIn() && svc.activeCount() >= BookingService.MAX_ACTIVE) {
            getChildren().add(banner("banner-err", "Vous avez atteint la limite de 3 réservations actives. "
                    + "Annulez-en une dans « Mes réservations » pour en réserver une nouvelle."));
        }
        if (!ses.loggedIn()) {
            Button login = UI.button("Se connecter", "btn-ghost", () -> app.showLogin(false, null));
            HBox b = new HBox(16, UI.label("Vous pouvez consulter les disponibilités. Connectez-vous pour réserver."), UI.spacer(), login);
            b.setAlignment(Pos.CENTER_LEFT);
            b.getStyleClass().add("banner-warn");
            getChildren().add(b);
        }

        // ----- colonne de gauche : terrains -----
        VBox terrains = new VBox(10, UI.label("Terrain", "h3"));
        ToggleGroup tg = new ToggleGroup();
        for (Terrain t : svc.terrains()) {
            ToggleButton tb = new ToggleButton();
            tb.setGraphic(new VBox(2, UI.label(t.nom(), "strong"), UI.label(t.desc(), "hint"),
                    UI.label(t.min() + " – " + t.max() + " DT", "strong")));
            tb.getStyleClass().add("terr-card");
            tb.setMaxWidth(Double.MAX_VALUE);
            tb.setToggleGroup(tg);
            tb.setSelected(t.id() == ses.terrainId);
            tb.selectedProperty().addListener((o, was, is) -> {
                if (is) {
                    ses.terrainId = t.id();
                    app.releaseSelection();
                    refresh();
                } else if (tg.getSelectedToggle() == null) {
                    tb.setSelected(true);   // un terrain reste toujours choisi
                }
            });
            terrains.getChildren().add(tb);
        }
        terrains.setPrefWidth(300);
        terrains.setMinWidth(300);

        // ----- colonne de droite : dates, légende, créneaux -----
        ToggleGroup dg = new ToggleGroup();
        HBox dates = new HBox(8);
        DateTimeFormatter dow = DateTimeFormatter.ofPattern("EEE", Locale.FRENCH);
        DateTimeFormatter mon = DateTimeFormatter.ofPattern("MMM", Locale.FRENCH);
        for (int i = 0; i < BookingService.MAX_DAYS_AHEAD; i++) {
            LocalDate d = BookingService.BASE_DATE.plusDays(i);
            ToggleButton db = new ToggleButton(d.format(dow) + "\n" + d.getDayOfMonth() + "\n" + d.format(mon));
            db.getStyleClass().add("date-btn");
            db.setToggleGroup(dg);
            db.setSelected(d.equals(ses.date));
            db.selectedProperty().addListener((o, was, is) -> {
                if (is) {
                    ses.date = d;
                    app.releaseSelection();
                    refresh();
                } else if (dg.getSelectedToggle() == null) {
                    db.setSelected(true);
                }
            });
            dates.getChildren().add(db);
        }
        ScrollPane strip = new ScrollPane(dates);
        strip.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        strip.setFitToHeight(true);
        strip.setPrefHeight(106);

        FlowPane legend = new FlowPane(22, 6,
                UI.label("Libre"), UI.label("Votre sélection"), UI.label("Complet"),
                UI.label("Bloqué par le stade"), UI.label("Délai dépassé"), UI.label("Votre réservation"));
        legend.getChildren().forEach(n -> n.getStyleClass().add("hint"));

        VBox right = new VBox(18, dateTitle, strip, legend, slots, summaryHolder);
        HBox.setHgrow(right, Priority.ALWAYS);

        HBox layout = new HBox(28, terrains, right);
        layout.setAlignment(Pos.TOP_LEFT);
        getChildren().add(layout);
        refresh();
    }

    private static HBox banner(String style, String text) {
        HBox b = new HBox(UI.label(text));
        b.getStyleClass().add(style);
        return b;
    }

    /** Reconstruit la grille des créneaux et la barre de sélection. */
    private void refresh() {
        var svc = app.svc();
        var ses = app.ses();
        dateTitle.setText("Date : " + RecapPane.longDate(ses.date));
        boolean limit = ses.loggedIn() && svc.activeCount() >= BookingService.MAX_ACTIVE;

        slots.getChildren().clear();
        for (int h = BookingService.OPEN_HOUR; h <= BookingService.LAST_START_HOUR; h++) {
            final int hour = h;
            SlotStatus st = svc.slotStatus(ses.terrainId, ses.date, hour);
            boolean selected = ses.hour != null && ses.hour == hour;
            String price = UI.money(svc.basePrice(ses.terrainId, ses.date, hour));

            String style;
            String caption;
            if (selected) { style = "slot-sel"; caption = "Sélectionné · " + price; }
            else switch (st) {
                case OCCUPE -> { style = "slot-taken"; caption = "Complet"; }
                case BLOQUE -> { style = "slot-blocked"; caption = "Bloqué par le stade"; }
                case PASSE -> { style = "slot-past"; caption = "Délai dépassé"; }
                case MIEN -> { style = "slot-mine"; caption = "Votre réservation"; }
                default -> { style = null; caption = limit ? "Limite atteinte" : price; }
            }
            Button b = new Button(UI.hourRange(hour) + "\n" + caption);
            b.getStyleClass().add("slot");
            if (style != null) b.getStyleClass().add(style);
            b.setOnAction(e -> onSlot(hour, st));
            slots.getChildren().add(b);
        }
        showSummary();
    }

    private void onSlot(int hour, SlotStatus st) {
        var ses = app.ses();
        if (st != SlotStatus.LIBRE) return;
        if (!ses.loggedIn()) {
            app.requireLoginFor(app::showCalendar, "Connectez-vous pour réserver ce créneau.");
            return;
        }
        if (ses.hour != null && ses.hour == hour) return;
        if (app.svc().activeCount() >= BookingService.MAX_ACTIVE) {
            app.toast("Limite de 3 réservations actives atteinte.");
            return;
        }
        app.selectSlot(hour);
        refresh();
    }

    private void showSummary() {
        var ses = app.ses();
        var svc = app.svc();
        summaryHolder.getChildren().clear();
        if (ses.hour == null) return;

        double base = svc.basePrice(ses.terrainId, ses.date, ses.hour);
        String tarif = (svc.isWeekend(ses.date) ? "week-end" : "semaine") + " · " + (ses.hour >= 18 ? "soir" : "jour");
        Label sum = UI.label(svc.terrain(ses.terrainId).nom() + " · " + ses.date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH))
                + " · " + UI.hourRange(ses.hour), "strong", "on-dark");
        Label price = UI.label("Tarif " + tarif + " : " + UI.money(base), "on-dark-muted");

        Label lock = UI.label("", "strong", "on-dark");
        lock.textProperty().bind(Bindings.createStringBinding(
                () -> "Verrouillé pour vous · " + UI.mmss(app.lockLeft().get()), app.lockLeft()));

        Button free = UI.button("Libérer", "btn-ghost btn-on-dark", () -> { app.releaseSelection(); refresh(); });
        Button next = UI.button("Continuer", "btn-lime", app::showOptions);
        HBox bar = new HBox(16, new VBox(2, sum, price), UI.spacer(), lock, free, next);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("sticky-bar");
        bar.setPadding(new Insets(16, 20, 16, 20));
        summaryHolder.getChildren().add(bar);
    }
}
