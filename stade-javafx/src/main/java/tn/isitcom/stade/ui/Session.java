package tn.isitcom.stade.ui;

import tn.isitcom.stade.model.Option;
import tn.isitcom.stade.model.Reservation;
import tn.isitcom.stade.model.User;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/** État de la session de l'utilisateur : compte connecté et réservation en cours de saisie. */
public class Session {
    public User user;                       // null = visiteur
    public int terrainId = 1;
    public LocalDate date = tn.isitcom.stade.service.BookingService.BASE_DATE.plusDays(1);
    public Integer hour;                    // créneau choisi (verrouillé), null si aucun
    public final Set<Option> options = new LinkedHashSet<>();
    public boolean payByCard = true;
    public boolean payTotal = true;
    public Reservation last;                // dernière réservation confirmée

    public boolean loggedIn() { return user != null; }

    public void clearSelection() {
        hour = null;
        options.clear();
        payByCard = true;
        payTotal = true;
    }
}
