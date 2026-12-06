package io.github.demask90.bracket;

import java.util.Objects;
import java.util.UUID;

/**
 * Chi entra nel sorteggio di una categoria: l'iscrizione, la squadra e la società (per la separazione; possono
 * mancare) e la testa di serie, da 1 in su, oppure null se non lo è.
 */
public record Partecipante(UUID iscrizione, UUID squadra, UUID societa, Integer testaDiSerie) {

    public Partecipante {
        Objects.requireNonNull(iscrizione, "iscrizione");
        if (testaDiSerie != null && testaDiSerie < 1) {
            throw new TabelloneNonValidoException("La testa di serie parte da 1: " + testaDiSerie);
        }
    }

    public boolean eTestaDiSerie() {
        return testaDiSerie != null;
    }

    /** Il gruppo da separare secondo il criterio; null se l'atleta non ne ha uno. */
    UUID gruppo(Separazione.Criterio criterio) {
        return switch (criterio) {
            case NESSUNO -> null;
            case SQUADRA -> squadra;
            case SOCIETA -> societa;
        };
    }
}
