package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.isitcom.stade.App;
import tn.isitcom.stade.model.Notif;

/** Écran Profil : informations, mot de passe, notifications (BF-03, BF-20). */
public class ProfileView extends VBox {

    public ProfileView(App app) {
        super(24);
        var user = app.ses().user;
        if (user == null) {
            getChildren().add(UI.button("Se connecter", "", () -> app.showLogin(false, null)));
            return;
        }

        TextField prenom = new TextField(user.prenom());
        TextField nom = new TextField(user.nom());
        TextField mail = new TextField(user.email());
        TextField tel = new TextField();
        tel.setPromptText("22 123 456");
        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(14);
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(50);
        form.getColumnConstraints().addAll(cc, cc);
        form.add(field("Prénom", prenom), 0, 0);
        form.add(field("Nom", nom), 1, 0);
        form.add(field("Adresse e-mail", mail), 0, 1, 2, 1);
        form.add(field("Téléphone", tel), 0, 2, 2, 1);
        VBox info = UI.card(UI.label("Informations personnelles", "h2"), form,
                UI.button("Enregistrer", "", () -> app.toast("Profil enregistré.")));

        PasswordField oldPwd = new PasswordField();
        PasswordField newPwd = new PasswordField();
        Label err = UI.label("", "err");
        UI.show(err, false);
        VBox pwd = UI.card(UI.label("Mot de passe", "h2"), field("Mot de passe actuel", oldPwd),
                field("Nouveau mot de passe (8 caractères minimum)", newPwd), err,
                UI.button("Changer le mot de passe", "btn-ghost", () -> {
                    if (newPwd.getText().length() < 8) { err.setText("Au moins 8 caractères."); UI.show(err, true); return; }
                    UI.show(err, false);
                    app.toast("Mot de passe modifié.");
                }));

        VBox notifs = new VBox(10);
        for (Notif n : app.svc().notifications()) {
            VBox row = new VBox(2, UI.label(n.message), UI.label(n.when + (n.lue ? "" : " · Non lue"), "hint"));
            row.setStyle("-fx-background-color: " + (n.lue ? "white" : "#EFF8F2")
                    + "; -fx-border-color: #D9D5C6; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 14;");
            notifs.getChildren().add(row);
        }
        HBox notifHead = new HBox(UI.label("Notifications", "h2"), UI.spacer(),
                UI.button("Tout marquer comme lu", "btn-ghost", () -> { app.svc().markAllRead(); app.showProfile(); }));
        notifHead.setAlignment(Pos.CENTER_LEFT);
        VBox notifCard = UI.card(notifHead, notifs);

        VBox leftCol = new VBox(20, info, pwd);
        getChildren().addAll(UI.label("Mon profil", "h1"), UI.equalRow(20, leftCol, notifCard));
    }

    private static VBox field(String label, TextInputControl in) {
        return new VBox(6, UI.label(label, "strong"), in);
    }
}
