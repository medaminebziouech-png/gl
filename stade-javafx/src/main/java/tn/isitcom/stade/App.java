package tn.isitcom.stade;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import tn.isitcom.stade.model.Reservation;
import tn.isitcom.stade.model.User;
import tn.isitcom.stade.service.BookingService;
import tn.isitcom.stade.ui.*;

/**
 * Point d'entrée de l'espace client (Membre B).
 * Gère la fenêtre, l'en-tête, la navigation entre écrans, le compte à rebours du verrou et les messages.
 */
public class App extends Application {
    private final BookingService svc = new BookingService();
    private final Session ses = new Session();
    private final IntegerProperty lockLeft = new SimpleIntegerProperty(0);

    private final BorderPane shell = new BorderPane();
    private final StackPane page = new StackPane();
    private final StackPane layers = new StackPane(shell);
    private Runnable afterLogin;
    private String activeNav = "home";

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage stage) {
        page.setAlignment(Pos.TOP_CENTER);
        page.setPadding(new javafx.geometry.Insets(32, 24, 48, 24));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        shell.setCenter(scroll);

        Scene scene = new Scene(layers, 1280, 820);
        scene.getStylesheets().add(getClass().getResource("/tn/isitcom/stade/style.css").toExternalForm());
        stage.setTitle("Stade Privé – Réservation de terrains");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.show();

        Timeline ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));
        ticker.setCycleCount(Timeline.INDEFINITE);
        ticker.play();

        showHome();
    }

    // ---------- accès pour les écrans ----------
    public BookingService svc() { return svc; }
    public Session ses() { return ses; }
    public IntegerProperty lockLeft() { return lockLeft; }

    // ---------- navigation ----------
    private void show(Region view, String nav) {
        if (!"book".equals(nav)) releaseSelection();
        activeNav = nav;
        view.setMaxWidth(1160);
        page.getChildren().setAll(view);
        shell.setTop(buildHeader());
    }

    public void showHome() { show(new HomeView(this), "home"); }
    public void showLogin(boolean signup, String note) { show(new LoginView(this, signup, note), "login"); }
    public void showCalendar() { show(new CalendarView(this), "book"); }
    public void showOptions() { show(new OptionsView(this), "book"); }
    public void showPayment() { show(new PaymentView(this), "book"); }
    public void showConfirm(Reservation r) { show(new ConfirmView(this, r), "book"); }
    public void showProfile() { show(new ProfileView(this), "profile"); }

    public void showMine() {
        if (!ses.loggedIn()) {
            afterLogin = this::showMine;
            showLogin(false, "Connectez-vous pour consulter vos réservations.");
            return;
        }
        show(new MyBookingsView(this), "mine");
    }

    // ---------- compte ----------
    public void login(User u, String message) {
        ses.user = u;
        Runnable next = afterLogin != null ? afterLogin : this::showHome;
        afterLogin = null;
        next.run();
        toast(message);
    }

    public void logout() {
        releaseSelection();
        ses.user = null;
        showHome();
        toast("Vous êtes déconnecté.");
    }

    public void requireLoginFor(Runnable action, String note) {
        afterLogin = action;
        showLogin(false, note);
    }

    // ---------- verrou de créneau ----------
    /** Tente de verrouiller un créneau (BF-08). Retourne false si quelqu'un d'autre l'a pris. */
    public boolean selectSlot(int hour) {
        svc.releaseLock();
        ses.clearSelection();
        if (!svc.tryLock(ses.terrainId, ses.date, hour)) {
            lockLeft.set(0);
            toast("Ce créneau n'est plus disponible, ou vous avez atteint la limite de réservations actives.");
            return false;
        }
        ses.hour = hour;
        lockLeft.set(svc.lockSecondsLeft());
        return true;
    }

    public void releaseSelection() {
        svc.releaseLock();
        ses.clearSelection();
        lockLeft.set(0);
    }

    private void tick() {
        int left = svc.lockSecondsLeft();
        lockLeft.set(left);
        if (ses.hour != null && left <= 0) {
            ses.clearSelection();
            Platform.runLater(() -> {
                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.setTitle("Réservation expirée");
                a.setHeaderText("Réservation expirée");
                a.setContentText("Le délai de 10 minutes est dépassé. Le créneau a été remis à disposition.");
                a.getDialogPane().getStylesheets().addAll(layers.getScene().getStylesheets());
                a.showAndWait();
                showCalendar();
            });
        }
    }

    // ---------- en-tête ----------
    private HBox buildHeader() {
        Button brand = new Button("Stade Privé");
        brand.getStyleClass().add("brand");
        brand.setOnAction(e -> showHome());

        HBox nav = UI.hbox(4,
                navButton("Accueil", "home", this::showHome),
                navButton("Réserver", "book", this::showCalendar),
                navButton("Mes réservations", "mine", this::showMine));

        HBox right = UI.hbox(8);
        if (ses.loggedIn()) {
            int unread = svc.unreadCount();
            Button notifs = navButton(unread > 0 ? "Notifications (" + unread + ")" : "Notifications", "", this::showProfile);
            Button me = navButton(ses.user.prenom(), "profile", this::showProfile);
            Button out = navButton("Déconnexion", "", this::logout);
            right.getChildren().addAll(notifs, me, out);
        } else {
            Button in = navButton("Se connecter", "", () -> showLogin(false, null));
            Button up = UI.button("Créer un compte", "btn-lime", () -> showLogin(true, null));
            right.getChildren().addAll(in, up);
        }

        HBox h = new HBox(24, brand, nav, UI.spacer(), right);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("header");
        return h;
    }

    private Button navButton(String text, String key, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("nav");
        if (!key.isEmpty() && key.equals(activeNav)) b.getStyleClass().add("nav-on");
        b.setOnAction(e -> action.run());
        return b;
    }

    // ---------- messages ----------
    public void toast(String message) {
        Label l = new Label(message);
        l.setWrapText(true);
        l.setMaxWidth(560);
        HBox box = new HBox(l);
        box.getStyleClass().add("toast");
        box.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(box, Pos.BOTTOM_CENTER);
        StackPane.setMargin(box, new javafx.geometry.Insets(0, 0, 28, 0));
        layers.getChildren().add(box);
        PauseTransition wait = new PauseTransition(Duration.seconds(3.5));
        wait.setOnFinished(e -> {
            FadeTransition fade = new FadeTransition(Duration.millis(300), box);
            fade.setToValue(0);
            fade.setOnFinished(x -> layers.getChildren().remove(box));
            fade.play();
        });
        wait.play();
    }
}
