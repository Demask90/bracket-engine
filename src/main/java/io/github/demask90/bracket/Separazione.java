package io.github.demask90.bracket;

import java.util.Objects;

/**
 * Separazione nel sorteggio: due parametri del regolamento, il criterio e la profondità. Le teste di serie
 * hanno la precedenza; quando non si può rispettare per intero, il sorteggio la rispetta il più possibile e non si
 * blocca. "Regione" arriverà quando la squadra avrà la sua regione come dato.
 */
public record Separazione(Criterio criterio, Profondita profondita) {

    public Separazione {
        Objects.requireNonNull(criterio, "criterio");
        Objects.requireNonNull(profondita, "profondita");
    }

    /** Nessuna separazione: il sorteggio guarda solo il seme. */
    public static Separazione nessuna() {
        return new Separazione(Criterio.NESSUNO, Profondita.META_OPPOSTE);
    }

    public enum Criterio {
        NESSUNO,
        SQUADRA,
        SOCIETA
    }

    public enum Profondita {
        /** Due dello stesso gruppo si incontrano il più tardi possibile: due compagni solo in finale. */
        META_OPPOSTE,
        /** Solo al primo turno non si incontrano. */
        PRIMO_TURNO
    }
}
