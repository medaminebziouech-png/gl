package tn.isitcom.stade.model;

/** Terrain louable. tarifs = {semaine jour, semaine soir, week-end jour, week-end soir} (RG-09). */
public record Terrain(int id, String nom, String desc, int[] tarifs) {
    public int min() { return tarifs[0]; }
    public int max() { return tarifs[3]; }
}
