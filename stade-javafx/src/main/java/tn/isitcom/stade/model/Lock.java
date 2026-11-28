package tn.isitcom.stade.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Verrou temporaire de 10 minutes sur un créneau (BF-08, RG-07). */
public record Lock(int terrainId, LocalDate date, int hour, LocalDateTime until) {}
