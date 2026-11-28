package tn.isitcom.stade.model;

public record User(String prenom, String nom, String email) {
    public String initiales() {
        return ("" + prenom.charAt(0) + nom.charAt(0)).toUpperCase();
    }
}
