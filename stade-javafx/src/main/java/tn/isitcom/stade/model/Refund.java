package tn.isitcom.stade.model;

/** Résultat du calcul de remboursement (RG-04 à RG-06). */
public record Refund(double hours, double rate, String rule, double amount) {}
