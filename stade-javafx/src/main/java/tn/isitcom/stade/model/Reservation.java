package tn.isitcom.stade.model;

import java.time.LocalDate;
import java.util.List;

public class Reservation {
    public final int id;
    public final String code;
    public final int terrainId;
    public final LocalDate date;
    public final int hour;
    public final double total;
    public final double paid;
    public final List<String> options;
    public Statut statut;
    public double refunded;

    public Reservation(int id, String code, int terrainId, LocalDate date, int hour,
                       double total, double paid, List<String> options, Statut statut) {
        this.id = id; this.code = code; this.terrainId = terrainId; this.date = date;
        this.hour = hour; this.total = total; this.paid = paid; this.options = options; this.statut = statut;
    }
}
