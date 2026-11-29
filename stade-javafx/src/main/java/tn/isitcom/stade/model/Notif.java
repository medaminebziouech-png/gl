package tn.isitcom.stade.model;

public class Notif {
    public final String message;
    public final String when;
    public boolean lue;

    public Notif(String message, String when, boolean lue) {
        this.message = message;
        this.when = when;
        this.lue = lue;
    }
}
