package tn.isitcom.stade.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.User;

import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Écran Connexion et inscription (UC2, UC3, BF-01, BF-02). */
public class LoginView extends HBox {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final App app;
    private final VBox formHolder = new VBox(16);

    /** Libellé, champ de saisie et message d'erreur. */
    private static class FormField {
        final VBox box;
        final TextInputControl in;
        final Label err = UI.label("", "err");

        FormField(String label, TextInputControl in, String prompt) {
            this.in = in;
            in.setPromptText(prompt);
            UI.show(err, false);
            Label l = UI.label(label, "strong");
            l.setLabelFor(in);
            box = new VBox(6, l, in, err);
        }

        /** Affiche ou masque l'erreur ; retourne true si le champ est valide. */
        boolean check(boolean tried, String message) {
            boolean show = !message.isEmpty() && (tried || !in.getText().isEmpty());
            err.setText(message);
            UI.show(err, show);
            if (show) { if (!in.getStyleClass().contains("input-bad")) in.getStyleClass().add("input-bad"); }
            else in.getStyleClass().remove("input-bad");
            return message.isEmpty();
        }
    }

    public LoginView(App app, boolean signup, String note) {
        this.app = app;

        VBox left = new VBox(18);
        left.getStyleClass().add("dark-pane");
        Label title = UI.label("Réservez le stade\nen quatre étapes.", "h1", "on-dark");
        Label sub = UI.label("Choisissez un terrain, un créneau, payez : votre code de réservation arrive aussitôt. "
                + "Plus de téléphone, plus de cahier.", "on-dark-muted");
        left.getChildren().addAll(title, sub, UI.spacer(), UI.pitch(320, 190, true));
        left.setPrefWidth(440);

        VBox right = new VBox(18);
        right.setPadding(new Insets(36, 40, 36, 40));
        right.setStyle("-fx-background-color: white;");
        right.setPrefWidth(520);
        HBox.setHgrow(right, Priority.ALWAYS);

        if (note != null) {
            HBox banner = new HBox(UI.label(note));
            banner.getStyleClass().add("banner-warn");
            right.getChildren().add(banner);
        }

        ToggleGroup tabs = new ToggleGroup();
        ToggleButton tLogin = tab("Connexion", tabs);
        ToggleButton tSignup = tab("Créer un compte", tabs);
        tabs.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) { a.setSelected(true); return; }
            setForm(b == tSignup);
        });
        (signup ? tSignup : tLogin).setSelected(true);
        HBox tabRow = UI.hbox(4, tLogin, tSignup);
        tabRow.setStyle("-fx-border-color: transparent transparent #D9D5C6 transparent; -fx-border-width: 0 0 1.5 0;");

        right.getChildren().addAll(tabRow, formHolder);
        getChildren().addAll(left, right);
        setStyle("-fx-background-color: white; -fx-border-color: #D9D5C6; -fx-background-radius: 20; -fx-border-radius: 20;");
        setForm(signup);
    }

    private ToggleButton tab(String text, ToggleGroup g) {
        ToggleButton t = new ToggleButton(text);
        t.getStyleClass().add("tab-btn");
        t.setToggleGroup(g);
        return t;
    }

    private void setForm(boolean signup) {
        formHolder.getChildren().setAll(signup ? signupForm() : loginForm());
    }

    // ---------- connexion ----------
    private VBox loginForm() {
        FormField email = new FormField("Adresse e-mail", new TextField("client@demo.tn"), "");
        FormField pwd = new FormField("Mot de passe", new PasswordField(), "");
        Label error = UI.label("", "err");
        UI.show(error, false);
        Button go = UI.button("Se connecter", "", () -> {
            String e = email.in.getText().trim();
            if (!EMAIL.matcher(e).matches()) { error.setText("Saisissez une adresse e-mail valide."); UI.show(error, true); return; }
            if (pwd.in.getText().isEmpty()) { error.setText("Saisissez votre mot de passe."); UI.show(error, true); return; }
            app.login(new User("Sami", "Gharbi", e), "Connexion réussie. Bonjour Sami !");
        });
        go.setMaxWidth(Double.MAX_VALUE);
        return new VBox(16, email.box, pwd.box, error, go,
                UI.label("Compte de démonstration : client@demo.tn, avec n'importe quel mot de passe.", "hint"));
    }

    // ---------- inscription avec validation des champs ----------
    private VBox signupForm() {
        FormField prenom = new FormField("Prénom", new TextField(), "");
        FormField nom = new FormField("Nom", new TextField(), "");
        FormField email = new FormField("Adresse e-mail", new TextField(), "nom@exemple.tn");
        FormField tel = new FormField("Téléphone", new TextField(), "22 123 456");
        FormField pwd = new FormField("Mot de passe", new PasswordField(), "");
        FormField pwd2 = new FormField("Confirmer le mot de passe", new PasswordField(), "");
        boolean[] tried = {false};

        Supplier<Boolean> validate = () -> {
            boolean ok = true;
            ok &= prenom.check(tried[0], prenom.in.getText().isBlank() ? "Le prénom est obligatoire." : "");
            ok &= nom.check(tried[0], nom.in.getText().isBlank() ? "Le nom est obligatoire." : "");
            String e = email.in.getText().trim();
            ok &= email.check(tried[0], e.isEmpty() ? "L'e-mail est obligatoire."
                    : !EMAIL.matcher(e).matches() ? "Adresse e-mail invalide."
                    : e.equalsIgnoreCase("client@demo.tn") ? "Cet e-mail est déjà utilisé." : "");   // test T-01
            String t = tel.in.getText();
            ok &= tel.check(tried[0], !t.isEmpty() && !t.matches("[0-9 +]{8,15}") ? "Numéro invalide (8 chiffres minimum)." : "");
            ok &= pwd.check(tried[0], pwd.in.getText().length() < 8 ? "Au moins 8 caractères." : "");
            ok &= pwd2.check(tried[0], !pwd2.in.getText().equals(pwd.in.getText()) ? "Les mots de passe ne correspondent pas." : "");
            return ok;
        };
        for (FormField f : new FormField[]{prenom, nom, email, tel, pwd, pwd2})
            f.in.textProperty().addListener((o, a, b) -> validate.get());

        Button go = UI.button("Créer mon compte", "", () -> {
            tried[0] = true;
            if (validate.get())
                app.login(new User(prenom.in.getText().trim(), nom.in.getText().trim(), email.in.getText().trim()),
                        "Compte créé. Bienvenue !");
        });
        go.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(50);
        grid.getColumnConstraints().addAll(c, c);
        grid.add(prenom.box, 0, 0);
        grid.add(nom.box, 1, 0);
        grid.add(email.box, 0, 1, 2, 1);
        grid.add(tel.box, 0, 2, 2, 1);
        grid.add(pwd.box, 0, 3);
        grid.add(pwd2.box, 1, 3);
        return new VBox(16, grid, go, UI.label("Le mot de passe doit contenir au moins 8 caractères.", "hint"));
    }
}
