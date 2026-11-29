package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Reservation;

/** Écran Confirmation : code de réservation et QR code en option (UC4 étape 7, BF-11). */
public class ConfirmView extends VBox {

    public ConfirmView(App app, Reservation r) {
        super(22);
        setMaxWidth(760);
        setAlignment(Pos.TOP_CENTER);

        Label check = new Label("✓");
        HBox dot = new HBox(check);
        dot.getStyleClass().add("success-dot");
        dot.setMaxSize(64, 64);
        VBox head = new VBox(8, dot, UI.label("Réservation confirmée", "h1"),
                UI.label("Un message de confirmation a été ajouté à vos notifications.", "hint"));
        head.setAlignment(Pos.CENTER);

        String options = r.options.isEmpty() ? "Aucune option" : "Options : " + String.join(", ", r.options);
        VBox info = new VBox(16,
                new VBox(2, UI.label("Code de réservation", "hint"), UI.label(r.code, "code")),
                new VBox(2, UI.label(app.svc().terrain(r.terrainId).nom(), "h3"),
                        UI.label(RecapPane.longDate(r.date) + " · " + UI.hourRange(r.hour)), UI.label(options, "hint")),
                new VBox(4, pair("Total", UI.money(r.total)), pair("Payé", UI.money(r.paid)),
                        pair("Reste à régler sur place", UI.money(r.total - r.paid))));
        HBox.setHgrow(info, Priority.ALWAYS);

        VBox qr = new VBox(8, qrCanvas(r.code), UI.label("QR code (en option)", "hint"));
        qr.setAlignment(Pos.CENTER);
        HBox card = new HBox(28, info, qr);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");

        HBox actions = new HBox(12, UI.button("Voir mes réservations", "", app::showMine),
                UI.button("Retour à l'accueil", "btn-ghost", app::showHome));
        actions.setAlignment(Pos.CENTER);
        getChildren().addAll(new Stepper(4), head, card, actions);
    }

    private static HBox pair(String k, String v) {
        HBox h = new HBox(24, UI.label(k, "hint"), UI.spacer(), UI.label(v, "strong"));
        h.setMaxWidth(320);
        return h;
    }

    /** QR code illustratif (motif déterministe tiré du code) ; à remplacer par ZXing si le QR réel est développé. */
    private static Canvas qrCanvas(String code) {
        final int n = 25, cell = 6, pad = 8;
        Canvas c = new Canvas(n * cell + 2 * pad, n * cell + 2 * pad);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, c.getWidth(), c.getHeight());
        g.setFill(Color.web("#0F2A1D"));
        long seed = 7;
        for (char ch : code.toCharArray()) seed = (seed * 31 + ch) % 2147483647L;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                boolean finder = (x < 8 && y < 8) || (x > 16 && y < 8) || (x < 8 && y > 16);
                seed = (seed * 48271) % 2147483647L;
                if (!finder && seed / 2147483647.0 < 0.48) g.fillRect(pad + x * cell, pad + y * cell, cell, cell);
            }
        }
        for (int[] o : new int[][]{{0, 0}, {18, 0}, {0, 18}}) {
            double x = pad + o[0] * cell, y = pad + o[1] * cell;
            g.setFill(Color.web("#0F2A1D")); g.fillRect(x, y, 7 * cell, 7 * cell);
            g.setFill(Color.WHITE);          g.fillRect(x + cell, y + cell, 5 * cell, 5 * cell);
            g.setFill(Color.web("#0F2A1D")); g.fillRect(x + 2 * cell, y + 2 * cell, 3 * cell, 3 * cell);
        }
        return c;
    }
}
