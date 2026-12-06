package io.github.demask90.bracket;

/**
 * Il terzo posto in un tabellone a eliminazione: parametro del regolamento, per gara e per disciplina.
 * Versionato e congelato all'apertura delle iscrizioni come gli altri.
 */
public enum TerzoPosto {
    /** I due perdenti delle semifinali salgono sul podio senza un incontro in più (valore predefinito). */
    DUE_BRONZI,
    /** I due perdenti delle semifinali si incontrano: l'incontro in più entra nel tabellone. */
    FINALINA,
    /** Nessun terzo posto. */
    NESSUNO
}
