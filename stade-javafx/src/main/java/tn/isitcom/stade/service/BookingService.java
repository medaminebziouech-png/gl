package tn.isitcom.stade.service;

import tn.isitcom.stade.model.*;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Supplier;

/**
 * Service de démonstration (données en mémoire) qui applique les règles de gestion du cahier des charges.
 * L'interface n'appelle que cette classe. Quand le Membre A aura terminé la couche DAO,
 * il suffira de garder les mêmes signatures de méthodes et de remplacer le corps par des appels aux DAO.
 */
public class BookingService {
    public static final int LOCK_SECONDS = 600;       // RG-07
    public static final int MAX_ACTIVE = 3;           // RG-10
    public static final int OPEN_HOUR = 10;           // RG-02 (créneaux de 60 min)
    public static final int LAST_START_HOUR = 22;
    public static final int MAX_DAYS_AHEAD = 30;      // RG-03
    public static final double ACOMPTE_RATE = 0.30;   // paramétrable
    public static final LocalDate BASE_DATE = LocalDate.of(2026, 11, 28);

    private final Supplier<LocalDateTime> clock;
    private final List<Terrain> terrains = List.of(
            new Terrain(1, "Terrain principal", "Football à 11 · 22 joueurs", new int[]{50, 70, 60, 80}),
            new Terrain(2, "Terrain 7 contre 7", "Football à 7 · 14 joueurs", new int[]{35, 50, 45, 60}),
            new Terrain(3, "Terrain mini-foot", "Football à 5 · 10 joueurs", new int[]{25, 35, 30, 40}));
    private final List<Option> options = List.of(
            new Option("eclairage", "Éclairage", "Projecteurs allumés pendant tout le créneau", 10),
            new Option("vestiaires", "Vestiaires", "Accès aux vestiaires et aux douches", 8),
            new Option("arbitre", "Arbitre", "Un arbitre du stade pour votre match", 25),
            new Option("ballon", "Ballon", "Ballon de match prêté", 5));
    private final List<Reservation> reservations = new ArrayList<>();
    private final List<Notif> notifs = new ArrayList<>();
    private Lock lock;

    /** Horloge simulée : démarre le 28 nov. 2026 à 08:30 puis avance en temps réel. */
    public BookingService() {
        this(simulatedClock());
        seed();
    }

    public BookingService(Supplier<LocalDateTime> clock) {
        this.clock = clock;
    }

    private static Supplier<LocalDateTime> simulatedClock() {
        long start = System.currentTimeMillis();
        LocalDateTime base = LocalDateTime.of(2026, 11, 28, 8, 30);
        return () -> base.plus(System.currentTimeMillis() - start, ChronoUnit.MILLIS);
    }

    private void seed() {
        LocalDate d = BASE_DATE;
        reservations.add(new Reservation(1, "R7K2M9QX", 1, d.plusDays(1), 19, 90, 90, List.of("Éclairage"), Statut.CONFIRMEE));
        reservations.add(new Reservation(2, "R4TP8WNA", 2, d, 11, 45, 45, List.of(), Statut.CONFIRMEE));
        reservations.add(new Reservation(3, "R9XB3QDE", 1, d.minusDays(14), 20, 80, 80, List.of(), Statut.TERMINEE));
        reservations.add(new Reservation(4, "R3LM6ZWT", 3, d.minusDays(20), 16, 30, 30, List.of("Ballon"), Statut.TERMINEE));
        Reservation c = new Reservation(5, "R8CV2JHK", 2, d.minusDays(6), 18, 60, 60, List.of(), Statut.ANNULEE);
        c.refunded = 60;
        reservations.add(c);
        notifs.add(new Notif("Rappel : votre match de 11:00 au Terrain 7 contre 7 a lieu aujourd’hui.", "Aujourd’hui, 08:00", false));
        notifs.add(new Notif("Votre réservation R7K2M9QX est confirmée.", "Hier, 21:14", true));
    }

    // ---------- consultation ----------
    public LocalDateTime now() { return clock.get(); }
    public List<Terrain> terrains() { return terrains; }
    public List<Option> options() { return options; }
    public List<Notif> notifications() { return notifs; }
    public Terrain terrain(int id) { return terrains.stream().filter(t -> t.id() == id).findFirst().orElseThrow(); }

    public double hoursUntil(LocalDate date, int hour) {
        return Duration.between(now(), date.atTime(hour, 0)).toMinutes() / 60.0;
    }

    public boolean isWeekend(LocalDate d) {
        return d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    /** RG-09 : prix de base selon le terrain, le type de jour et la tranche horaire. */
    public double basePrice(int terrainId, LocalDate date, int hour) {
        int[] t = terrain(terrainId).tarifs();
        return t[(isWeekend(date) ? 2 : 0) + (hour >= 18 ? 1 : 0)];
    }

    public double total(int terrainId, LocalDate date, int hour, Collection<Option> chosen) {
        double p = basePrice(terrainId, date, hour);
        for (Option o : chosen) p += o.prix();
        return p;
    }

    public double acompte(double total) { return Math.round(total * ACOMPTE_RATE); }

    public SlotStatus slotStatus(int terrainId, LocalDate date, int hour) {
        Reservation mine = reservations.stream()
                .filter(r -> r.terrainId == terrainId && r.date.equals(date) && r.hour == hour && r.statut != Statut.EXPIREE)
                .reduce((a, b) -> b).orElse(null);
        if (mine != null && mine.statut == Statut.CONFIRMEE) return SlotStatus.MIEN;
        if (hoursUntil(date, hour) < 2) return SlotStatus.PASSE;                 // RG-03
        if (mine != null && mine.statut == Statut.ANNULEE) return SlotStatus.LIBRE; // BF-16
        if (lock != null && lock.terrainId() == terrainId && lock.date().equals(date) && lock.hour() == hour) return SlotStatus.LIBRE;
        long off = ChronoUnit.DAYS.between(BASE_DATE, date);
        int h = Math.floorMod((int) (terrainId * 31 + off * 17 + hour * 7), 11);
        if (h == 0 || h == 3 || h == 9) return SlotStatus.OCCUPE;  // données de démonstration
        if (h == 7) return SlotStatus.BLOQUE;
        return SlotStatus.LIBRE;
    }

    // ---------- verrouillage (BF-08, RG-01, RG-07) ----------
    /** Opération atomique, comme l'UPDATE conditionnel de la base : un seul appelant obtient le verrou. */
    public synchronized boolean tryLock(int terrainId, LocalDate date, int hour) {
        if (activeCount() >= MAX_ACTIVE) return false;
        if (slotStatus(terrainId, date, hour) != SlotStatus.LIBRE) return false;
        lock = new Lock(terrainId, date, hour, now().plusSeconds(LOCK_SECONDS));
        return true;
    }

    public synchronized void releaseLock() { lock = null; }

    /** Secondes restantes du verrou, 0 s'il a expiré (le créneau redevient disponible). */
    public synchronized int lockSecondsLeft() {
        if (lock == null) return 0;
        long s = Duration.between(now(), lock.until()).getSeconds();
        if (s <= 0) { lock = null; return 0; }
        return (int) Math.min(s, LOCK_SECONDS);
    }

    // ---------- réservation (UC4, UC5) ----------
    public synchronized Reservation confirm(int terrainId, LocalDate date, int hour, List<Option> chosen, double paid) {
        double total = total(terrainId, date, hour, chosen);
        List<String> labels = new ArrayList<>();
        for (Option o : chosen) labels.add(o.label());
        int id = reservations.stream().mapToInt(r -> r.id).max().orElse(0) + 1;
        Reservation r = new Reservation(id, newCode(), terrainId, date, hour, total, paid, labels, Statut.CONFIRMEE);
        reservations.add(r);
        notifs.add(0, new Notif("Votre réservation " + r.code + " est confirmée : " + terrain(terrainId).nom()
                + ", " + date + ", " + String.format("%02d:00", hour) + ".", "À l’instant", false));
        lock = null;
        return r;
    }

    private String newCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        while (true) {
            StringBuilder sb = new StringBuilder("R");
            for (int i = 0; i < 7; i++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            String c = sb.toString();
            if (reservations.stream().noneMatch(r -> r.code.equals(c))) return c;   // code UNIQUE
        }
    }

    // ---------- mes réservations / annulation (UC6, UC7) ----------
    public List<Reservation> reservations(Statut statut) {
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.statut != statut) continue;
            if (statut == Statut.CONFIRMEE && hoursUntil(r.date, r.hour) <= 0) continue;
            out.add(r);
        }
        out.sort(Comparator.comparing((Reservation r) -> r.date.atTime(r.hour, 0)));
        return out;
    }

    public int activeCount() { return reservations(Statut.CONFIRMEE).size(); }

    /** RG-04 à RG-06 : 100 % à 24 h ou plus, 50 % entre 24 h et 6 h, 0 % en dessous. */
    public Refund refund(Reservation r) {
        double h = hoursUntil(r.date, r.hour);
        double rate = 0;
        String rule = "RG-06";
        if (h >= 24) { rate = 1; rule = "RG-04"; }
        else if (h >= 6) { rate = 0.5; rule = "RG-05"; }
        return new Refund(h, rate, rule, Math.round(r.paid * rate * 100) / 100.0);
    }

    public synchronized Refund cancel(int reservationId) {
        Reservation r = reservations.stream().filter(x -> x.id == reservationId).findFirst().orElseThrow();
        if (r.statut != Statut.CONFIRMEE || hoursUntil(r.date, r.hour) <= 0)
            throw new IllegalStateException("Annulation impossible : créneau commencé ou passé (RG-06).");
        Refund f = refund(r);
        r.statut = Statut.ANNULEE;
        r.refunded = f.amount();
        notifs.add(0, new Notif("Votre réservation " + r.code + " est annulée. Remboursement : " + (int) f.amount() + " DT.", "À l’instant", false));
        return f;
    }

    public int unreadCount() { return (int) notifs.stream().filter(n -> !n.lue).count(); }
    public void markAllRead() { notifs.forEach(n -> n.lue = true); }
}
