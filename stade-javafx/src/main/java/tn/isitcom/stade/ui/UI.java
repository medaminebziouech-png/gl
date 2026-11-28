package tn.isitcom.stade.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.Locale;

/** Petites fabriques de composants pour garder les écrans lisibles. */
public final class UI {
    private UI() {}

    public static Label label(String text, String... styles) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.getStyleClass().addAll(styles);
        return l;
    }

    public static Button button(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("btn");
        for (String s : style.split(" ")) if (!s.isEmpty()) b.getStyleClass().add(s);
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("btn");
        b.setOnAction(e -> action.run());
        return b;
    }

    public static VBox vbox(double spacing, Node... children) {
        VBox v = new VBox(spacing, children);
        return v;
    }

    public static HBox hbox(double spacing, Node... children) {
        HBox h = new HBox(spacing, children);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static VBox card(Node... children) {
        VBox c = new VBox(14, children);
        c.getStyleClass().add("card");
        return c;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    /** Ligne de colonnes de largeur égale. */
    public static HBox equalRow(double spacing, Node... children) {
        HBox h = new HBox(spacing);
        for (Node n : children) {
            HBox.setHgrow(n, Priority.ALWAYS);
            if (n instanceof Region r) { r.setPrefWidth(0); r.setMaxWidth(Double.MAX_VALUE); }
            h.getChildren().add(n);
        }
        return h;
    }

    public static Region separator() {
        Region r = new Region();
        r.getStyleClass().add("sep");
        return r;
    }

    public static void show(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }

    public static String money(double v) {
        if (v == Math.rint(v)) return String.format(Locale.FRANCE, "%d DT", (long) v);
        return String.format(Locale.FRANCE, "%.2f DT", v);
    }

    public static String hourRange(int h) {
        return String.format("%02d:00 – %02d:00", h, h + 1);
    }

    public static String mmss(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    /** Schéma de terrain dessiné à la main (en attendant les vraies photos). */
    public static Canvas pitch(double w, double h, boolean rounded) {
        Canvas c = new Canvas(w, h);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(Color.web("#17794A"));
        g.fillRoundRect(0, 0, w, h, rounded ? 16 : 0, rounded ? 16 : 0);
        g.setStroke(Color.web("#FFFFFF", 0.9));
        g.setLineWidth(2);
        double m = 14;
        g.strokeRect(m, m, w - 2 * m, h - 2 * m);
        g.strokeLine(w / 2, m, w / 2, h - m);
        double r = h * 0.15;
        g.strokeOval(w / 2 - r, h / 2 - r, 2 * r, 2 * r);
        double bw = w * 0.14, bh = h * 0.5;
        g.strokeRect(m, (h - bh) / 2, bw, bh);
        g.strokeRect(w - m - bw, (h - bh) / 2, bw, bh);
        return c;
    }

    public static Insets pad(double v) { return new Insets(v); }
}
